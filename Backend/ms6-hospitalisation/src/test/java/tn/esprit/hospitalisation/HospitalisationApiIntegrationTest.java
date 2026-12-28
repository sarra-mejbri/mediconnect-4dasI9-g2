package tn.esprit.hospitalisation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.esprit.hospitalisation.client.RendezVousClient;
import tn.esprit.hospitalisation.consumer.ResultatConsumer;
import tn.esprit.hospitalisation.dto.RendezVousDTO;
import tn.esprit.hospitalisation.dto.RendezVousRequest;
import tn.esprit.hospitalisation.repository.AdmissionRepository;
import tn.esprit.hospitalisation.repository.AlerteHospitalisationRepository;
import tn.esprit.hospitalisation.repository.ChambreRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tests d'integration de MS6 : vraie application Spring, base H2, RabbitMQ et MS3 simules. */
@SpringBootTest
@AutoConfigureMockMvc
class HospitalisationApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AdmissionRepository admissions;
    @Autowired ChambreRepository chambres;
    @Autowired AlerteHospitalisationRepository alertes;
    @Autowired ResultatConsumer consumer;
    @Autowired MeterRegistry metriques;
    @MockBean RabbitTemplate rabbitTemplate;
    @MockBean RendezVousClient rendezVousClient;

    @BeforeEach
    void viderLaBase() {
        admissions.deleteAll(); // supprime aussi les sejours et les sorties
        chambres.deleteAll();
        alertes.deleteAll();
    }

    // ---------------------------------------------------------------- outils

    private static RequestPostProcessor role(String role) {
        return jwt().jwt(j -> j.claim("preferred_username", role.toLowerCase() + "1"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private ResultActions appel(MockHttpServletRequestBuilder requete, String role, String body) throws Exception {
        requete.with(role(role));
        if (body != null) requete.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(requete);
    }

    private long creer(String url, String role, String body) throws Exception {
        return json(appel(post(url), role, body).andExpect(status().isCreated())).get("id").asLong();
    }

    private JsonNode json(ResultActions r) throws Exception {
        return mapper.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private long admettre(String patientId) throws Exception {
        return creer("/api/admissions", "MEDECIN",
                "{\"patientId\":\"" + patientId + "\",\"medecinId\":\"M001\",\"type\":\"URGENCE\"}");
    }

    private long chambre(String numero) throws Exception {
        return creer("/api/rooms", "ADMIN",
                "{\"numero\":\"" + numero + "\",\"service\":\"Cardiologie\",\"type\":\"SIMPLE\"}");
    }

    private ResultActions attribuer(long admission, long chambre) throws Exception {
        return appel(post("/api/admissions/" + admission + "/stays"), "MEDECIN", "{\"chambreId\":" + chambre + "}");
    }

    private long sejour(long admission, long chambre) throws Exception {
        return json(attribuer(admission, chambre).andExpect(status().isCreated())).get("id").asLong();
    }

    private ResultActions sortie(long admission, String complement) throws Exception {
        return appel(post("/api/admissions/" + admission + "/discharge"), "MEDECIN",
                "{\"type\":\"DOMICILE\"" + complement + "}");
    }

    private ResultActions modifierSejour(long admission, long sejour, String body) throws Exception {
        return appel(put("/api/admissions/" + admission + "/stays/" + sejour), "MEDECIN", body);
    }

    private JsonNode lireSejour(long admission, long sejour) throws Exception {
        return json(appel(get("/api/admissions/" + admission + "/stays/" + sejour), "MEDECIN", null)
                .andExpect(status().isOk()));
    }

    // ---------------------------------------------------------------- bug 1 : chambre occupee deux fois

    @Test
    void unSejourTermineNePeutPasReprendreUneChambreOccupee() throws Exception {
        long c = chambre("101"), autre = chambre("102");
        long a1 = admettre("P001"), a2 = admettre("P002");
        long s1 = sejour(a1, c);
        modifierSejour(a1, s1, "{\"statut\":\"TERMINE\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.dateFin").isNotEmpty());
        sejour(a2, c);

        modifierSejour(a1, s1, "{\"statut\":\"EN_COURS\"}").andExpect(status().isConflict());
        attribuer(a1, c).andExpect(status().isConflict());
        attribuer(a1, autre).andExpect(status().isCreated());
    }

    @Test
    void unSejourTermineReprendSiLaChambreEstLibre() throws Exception {
        long a = admettre("P001"), s = sejour(a, chambre("101"));
        modifierSejour(a, s, "{\"statut\":\"TERMINE\"}").andExpect(status().isOk());
        modifierSejour(a, s, "{\"statut\":\"EN_COURS\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.dateFin").isEmpty());
    }

    @Test
    void unPatientNaPasDeuxSejoursEnCoursEtUnPatientSortiNeReprendPas() throws Exception {
        long a = admettre("P001"), c1 = chambre("101"), c2 = chambre("102");
        long s1 = sejour(a, c1), s2 = sejour(a, c2); // changement de chambre : s1 est termine
        assertThat(lireSejour(a, s1).get("statut").asText()).isEqualTo("TERMINE");
        modifierSejour(a, s1, "{\"statut\":\"EN_COURS\"}").andExpect(status().isConflict());

        sortie(a, "").andExpect(status().isCreated());
        modifierSejour(a, s2, "{\"statut\":\"EN_COURS\"}").andExpect(status().isConflict());
    }

    @Test
    void deuxSejoursNePeuventPasSeChevaucherDansLePasse() throws Exception {
        long c = chambre("101"), a1 = admettre("P001"), a2 = admettre("P002");
        long s1 = sejour(a1, c);
        modifierSejour(a1, s1, "{\"dateDebut\":\"2026-11-01T08:00:00\",\"dateFin\":\"2026-11-10T08:00:00\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("TERMINE"));

        String url = "/api/admissions/" + a2 + "/stays";
        appel(post(url), "MEDECIN", "{\"chambreId\":" + c + ",\"dateDebut\":\"2026-11-05T08:00:00\"}")
                .andExpect(status().isConflict());
        appel(post(url), "MEDECIN", "{\"chambreId\":" + c + ",\"dateDebut\":\"2026-11-10T08:00:00\"}")
                .andExpect(status().isCreated());
        modifierSejour(a1, s1, "{\"dateFin\":\"2026-10-01T08:00:00\"}").andExpect(status().isConflict());
    }

    // ---------------------------------------------------------------- bug 2 : annulation de sortie

    @Test
    void annulerUneSortieRendSaChambreAuPatient() throws Exception {
        long a = admettre("P001"), c1 = chambre("101"), c2 = chambre("102");
        long ancien = sejour(a, c1), dernier = sejour(a, c2);
        sortie(a, "").andExpect(status().isCreated());
        // La date de sortie corrigee est reportee sur le sejour, qui reste retrouvable
        appel(put("/api/admissions/" + a + "/discharge"), "MEDECIN",
                "{\"type\":\"DOMICILE\",\"dateSortie\":\"2099-01-01T10:00:00\"}").andExpect(status().isOk());
        assertThat(lireSejour(a, dernier).get("dateFin").asText()).startsWith("2099-01-01T10:00");

        appel(delete("/api/admissions/" + a + "/discharge"), "MEDECIN", null).andExpect(status().isNoContent());

        appel(get("/api/admissions/" + a), "MEDECIN", null).andExpect(jsonPath("$.statut").value("EN_COURS"));
        appel(get("/api/admissions/" + a + "/discharge"), "MEDECIN", null).andExpect(status().isNotFound());
        assertThat(lireSejour(a, dernier).get("statut").asText()).isEqualTo("EN_COURS");
        assertThat(lireSejour(a, dernier).get("dateFin").isNull()).isTrue();
        assertThat(lireSejour(a, ancien).get("statut").asText()).isEqualTo("TERMINE");
    }

    @Test
    void annulerUneSortieNePrendPasUneChambreReattribuee() throws Exception {
        long c = chambre("101"), a1 = admettre("P001"), a2 = admettre("P002");
        long s1 = sejour(a1, c);
        sortie(a1, "").andExpect(status().isCreated());
        long s2 = sejour(a2, c);

        appel(delete("/api/admissions/" + a1 + "/discharge"), "MEDECIN", null).andExpect(status().isNoContent());

        assertThat(lireSejour(a1, s1).get("statut").asText()).isEqualTo("TERMINE");
        assertThat(lireSejour(a2, s2).get("statut").asText()).isEqualTo("EN_COURS");
        attribuer(a1, chambre("102")).andExpect(status().isCreated());
    }

    // ---------------------------------------------------------------- un patient = une seule admission en cours

    @Test
    void unPatientDejaHospitaliseNePeutPasEtreAdmisDeNouveau() throws Exception {
        long premiere = admettre("P001"), autre = admettre("P002");
        String p001 = "{\"patientId\":\"P001\",\"medecinId\":\"M001\",\"type\":\"URGENCE\",\"motif\":\"x\"}";
        appel(post("/api/admissions"), "MEDECIN", p001).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());
        verify(rabbitTemplate, times(2)).convertAndSend(eq("admissionCreee.ms7"), any(Object.class)); // pas de 3e evenement
        appel(put("/api/admissions/" + autre), "MEDECIN", p001).andExpect(status().isConflict());
        appel(put("/api/admissions/" + premiere), "MEDECIN", p001).andExpect(status().isOk());

        // Apres sa sortie il peut revenir, mais l'ancienne sortie ne peut plus etre annulee
        sortie(premiere, "").andExpect(status().isCreated());
        admettre("P001");
        appel(delete("/api/admissions/" + premiere + "/discharge"), "MEDECIN", null).andExpect(status().isConflict());
        appel(get("/api/admissions/" + premiere), "MEDECIN", null).andExpect(jsonPath("$.statut").value("TERMINE"));
    }

    // ---------------------------------------------------------------- Keycloak

    @Test
    void sansToken401EtMauvaisRole403() throws Exception {
        mvc.perform(get("/api/admissions")).andExpect(status().isUnauthorized());
        long a = admettre("P001");
        String admission = "{\"patientId\":\"P001\",\"medecinId\":\"M001\",\"type\":\"URGENCE\"}";
        for (String role : new String[]{"PATIENT", "PHARMACIEN", "LABORANTIN"}) {
            appel(post("/api/admissions"), role, admission).andExpect(status().isForbidden());
            appel(put("/api/admissions/" + a), role, admission).andExpect(status().isForbidden());
            appel(delete("/api/admissions/" + a), role, null).andExpect(status().isForbidden());
            appel(post("/api/admissions/" + a + "/stays"), role, "{\"chambreId\":1}").andExpect(status().isForbidden());
            appel(post("/api/admissions/" + a + "/discharge"), role, "{\"type\":\"DOMICILE\"}").andExpect(status().isForbidden());
            appel(get("/api/admissions/alerts"), role, null).andExpect(status().isForbidden());
            appel(get("/api/rooms/available"), role, null).andExpect(status().isOk()); // utilise par MS5
        }
        appel(post("/api/rooms"), "MEDECIN", "{\"numero\":\"1\",\"service\":\"X\",\"type\":\"SIMPLE\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void unTokenSansRoleMediConnectEstRefusePartout() throws Exception {
        for (String url : new String[]{"/api/admissions", "/api/admissions/1", "/api/admissions/1/stays",
                "/api/admissions/1/stays/1", "/api/admissions/1/discharge", "/api/admissions/alerts",
                "/api/rooms", "/api/rooms/available", "/api/rooms/1"}) {
            appel(get(url), "INCONNU", null).andExpect(status().isForbidden());
        }
    }

    @Test
    void unPatientNeVoitQueSesAdmissions() throws Exception {
        long mienne = admettre("P001"), autre = admettre("P002");
        long s = sejour(autre, chambre("101"));
        sortie(autre, "").andExpect(status().isCreated());

        appel(get("/api/admissions").param("patientId", "P002"), "PATIENT", null)
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(mienne));
        for (String chemin : new String[]{"", "/stays", "/stays/" + s, "/discharge"}) {
            appel(get("/api/admissions/" + autre + chemin), "PATIENT", null).andExpect(status().isForbidden());
        }
        appel(get("/api/admissions/" + mienne + "/stays"), "PATIENT", null).andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- erreurs (Problem Details, RFC 9457)

    /** Verifie le format commun ; "message" est le champ affiche par le front */
    private ResultActions probleme(ResultActions r, int statut, String titre, String instance) throws Exception {
        return r.andExpect(status().is(statut))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(statut))
                .andExpect(jsonPath("$.title").value(titre))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").value(instance))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void uneRequeteInvalideRenvoie400() throws Exception {
        String url = "/api/admissions";
        probleme(appel(post(url), "MEDECIN", "{\"patientId\":\"P001\",\"type\":\"URGENCE\"}"), 400, "Données invalides", url)
                .andExpect(jsonPath("$.champs.medecinId").isNotEmpty())
                .andExpect(jsonPath("$.champs.patientId").doesNotExist());
        probleme(appel(post(url), "MEDECIN", "{\"patientId\":\"P001\",\"medecinId\":\"M001\",\"type\":\"AUTRE\"}"),
                400, "Requête illisible", url);
        probleme(appel(post(url), "MEDECIN", "{\"patientId\":"), 400, "Requête illisible", url);
        probleme(appel(get(url + "/abc"), "MEDECIN", null), 400, "Paramètre invalide", url + "/abc");
        probleme(appel(get(url).param("statut", "FINI"), "MEDECIN", null), 400, "Paramètre invalide", url);
        assertThat(admissions.count()).isZero();

        long a = admettre("P001");
        probleme(appel(post(url + "/" + a + "/stays"), "MEDECIN", "{}"), 400, "Données invalides", url + "/" + a + "/stays");
        probleme(appel(post(url + "/" + a + "/discharge"), "MEDECIN", "{}"), 400, "Données invalides", url + "/" + a + "/discharge");
    }

    @Test
    void lesAutresErreursOntLeMemeFormat() throws Exception {
        String url = "/api/admissions";
        probleme(mvc.perform(get(url)), 401, "Non authentifié", url);
        probleme(mvc.perform(get(url).header("Authorization", "Bearer faux")), 401, "Non authentifié", url);
        probleme(appel(get(url + "/alerts"), "PATIENT", null), 403, "Accès refusé", url + "/alerts");
        long autre = admettre("P002");
        probleme(appel(get(url + "/" + autre), "PATIENT", null), 403, "Accès refusé", url + "/" + autre);
        probleme(appel(get(url + "/999999"), "MEDECIN", null), 404, "Ressource introuvable", url + "/999999");
        probleme(appel(post(url), "MEDECIN", "{\"patientId\":\"P002\",\"medecinId\":\"M001\",\"type\":\"URGENCE\"}"),
                409, "Règle métier non respectée", url)
                .andExpect(jsonPath("$.message").value("Ce patient est déjà hospitalisé : enregistrez d'abord sa sortie"));
    }

    // ---------------------------------------------------------------- metriques (Prometheus)

    private double jauge(String nom, String... tags) {
        return metriques.get("hospitalisation." + nom).tags(tags).gauge().value();
    }

    @Test
    void lesMetriquesSuiventLesAdmissionsEtLesChambres() throws Exception {
        double admissionsAvant = metriques.get("hospitalisation.admissions").tag("type", "URGENCE").counter().count();
        double sortiesAvant = metriques.get("hospitalisation.sorties").tag("type", "DOMICILE").counter().count();
        long c = chambre("101"), a = admettre("P001");
        chambre("102");
        sejour(a, c);
        alerte("m1", "P002");

        assertThat(jauge("patients.hospitalises")).isEqualTo(1);
        assertThat(jauge("chambres", "etat", "occupee")).isEqualTo(1);
        assertThat(jauge("chambres", "etat", "libre")).isEqualTo(1);
        assertThat(jauge("alertes.en.attente")).isEqualTo(1);

        sortie(a, "").andExpect(status().isCreated());
        assertThat(jauge("patients.hospitalises")).isZero();
        assertThat(jauge("chambres", "etat", "libre")).isEqualTo(2);
        assertThat(jauge("rendezvous.a.planifier")).isEqualTo(1);
        assertThat(metriques.get("hospitalisation.admissions").tag("type", "URGENCE").counter().count())
                .isEqualTo(admissionsAvant + 1);
        assertThat(metriques.get("hospitalisation.sorties").tag("type", "DOMICILE").counter().count())
                .isEqualTo(sortiesAvant + 1);
    }

    // ---------------------------------------------------------------- RabbitMQ

    @Test
    void admissionEtSortiePublientLeursEvenements() throws Exception {
        long a = admettre("P\\\"1"); // un guillemet ne doit pas casser le JSON
        ArgumentCaptor<Object> ms2 = ArgumentCaptor.forClass(Object.class), ms7 = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(eq("admissionCreee.ms2"), ms2.capture());
        verify(rabbitTemplate).convertAndSend(eq("admissionCreee.ms7"), ms7.capture());
        assertThat(ms2.getValue()).isEqualTo(ms7.getValue());
        verifierEvenement(ms2.getValue(), a, "P\"1", "URGENCE");

        sortie(a, "").andExpect(status().isCreated());
        ArgumentCaptor<Object> fin = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(eq("sortieEnregistree.ms7"), fin.capture());
        verifierEvenement(fin.getValue(), a, "P\"1", "DOMICILE");
    }

    private void verifierEvenement(Object message, long admissionId, String patientId, String type) throws Exception {
        JsonNode e = mapper.readTree((String) message);
        assertThat(e.get("eventId").asText()).hasSize(36);
        assertThat(e.get("date").asText()).isNotBlank();
        assertThat(e.get("admissionId").asLong()).isEqualTo(admissionId);
        assertThat(e.get("patientId").asText()).isEqualTo(patientId);
        assertThat(e.get("type").asText()).isEqualTo(type);
    }

    @Test
    void rabbitMqArreteNeBloquePasLAdmission() throws Exception {
        doThrow(new AmqpConnectException(new RuntimeException("arrete")))
                .when(rabbitTemplate).convertAndSend(anyString(), any(Object.class));
        admettre("P001");
        assertThat(admissions.count()).isEqualTo(1);
    }

    @Test
    void seulUnResultatCritiqueCreeUneAlerteSansAdmission() throws Exception {
        String critique = "{\"eventId\":\"e1\",\"date\":\"2026-12-27T10:00:00\",\"demandeId\":2,"
                + "\"patientId\":\"P001\",\"interpretation\":\"CRITIQUE\"}";
        consumer.recevoirResultatDisponible(critique);
        consumer.recevoirResultatDisponible(critique); // recu deux fois
        consumer.recevoirResultatDisponible(critique.replace("e1", "e2").replace("CRITIQUE", "NORMAL"));
        consumer.recevoirResultatDisponible("pas du json");
        consumer.recevoirResultatDisponible("{\"interpretation\":\"CRITIQUE\"}");

        assertThat(admissions.count()).isZero();
        appel(get("/api/admissions/alerts"), "MEDECIN", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].patientId").value("P001"))
                .andExpect(jsonPath("$[0].demandeId").value(2))
                .andExpect(jsonPath("$[0].date").value("2026-12-27T10:00:00"));
    }

    private void alerte(String eventId, String patientId) {
        consumer.recevoirResultatDisponible("{\"eventId\":\"" + eventId + "\",\"date\":\"2026-12-27T10:00:00\","
                + "\"demandeId\":2,\"patientId\":\"" + patientId + "\",\"interpretation\":\"CRITIQUE\"}");
    }

    private JsonNode alertes(boolean traitee) throws Exception {
        return json(appel(get("/api/admissions/alerts?traitee=" + traitee), "MEDECIN", null).andExpect(status().isOk()));
    }

    @Test
    void leMedecinAdmetOuIgnoreLePatientDUneAlerte() throws Exception {
        alerte("a1", "P001");
        alerte("a2", "P002");
        alerte("a3", "P003");

        admettre("P001"); // l'admission traite l'alerte de P001 seulement
        assertThat(alertes(false)).hasSize(2);

        long id = json(appel(get("/api/admissions/alerts").param("patientId", "P002"), "MEDECIN", null)).get(0).get("id").asLong();
        String ignorer = "/api/admissions/alerts/" + id + "/ignore";
        for (String role : new String[]{"PATIENT", "PHARMACIEN", "LABORANTIN"}) {
            appel(put(ignorer), role, null).andExpect(status().isForbidden());
        }
        appel(put(ignorer), "MEDECIN", null).andExpect(status().isOk()).andExpect(jsonPath("$.traitee").value(true));
        appel(put("/api/admissions/alerts/999999/ignore"), "MEDECIN", null).andExpect(status().isNotFound());

        assertThat(alertes(false)).hasSize(1);
        assertThat(alertes(false).get(0).get("patientId").asText()).isEqualTo("P003");
        assertThat(alertes(true)).hasSize(2); // historique conserve
        assertThat(admissions.count()).isEqualTo(1); // ignorer n'admet personne
    }

    @Test
    void uneAdmissionRefuseeLaisseLAlerteATraiter() throws Exception {
        admettre("P001");
        alerte("a1", "P001");
        appel(post("/api/admissions"), "MEDECIN", "{\"patientId\":\"P001\",\"medecinId\":\"M001\",\"type\":\"URGENCE\"}")
                .andExpect(status().isConflict());
        assertThat(alertes(false)).hasSize(1);
    }

    // ---------------------------------------------------------------- OpenFeign vers MS3

    @Test
    void laSortieReserveLeRendezVousDeSuivi() throws Exception {
        when(rendezVousClient.reserver(any())).thenReturn(new RendezVousDTO(55L));
        long a = admettre("P001");
        sortie(a, ",\"creneauId\":7").andExpect(status().isCreated())
                .andExpect(jsonPath("$.rendezVousId").value(55))
                .andExpect(jsonPath("$.statutRendezVous").value("PLANIFIE"));
        verify(rendezVousClient).reserver(new RendezVousRequest("P001", 7L, "Suivi après hospitalisation"));
    }

    @Test
    void ms3ArreteLaSortieEstEnregistreeEtLeRendezVousPeutEtrePlanifiePlusTard() throws Exception {
        when(rendezVousClient.reserver(any())).thenThrow(new RuntimeException("MS3 arrete"));
        long a = admettre("P001");
        sortie(a, ",\"creneauId\":7").andExpect(status().isCreated())
                .andExpect(jsonPath("$.statutRendezVous").value("A_PLANIFIER"));
        appel(get("/api/admissions/" + a), "MEDECIN", null).andExpect(jsonPath("$.statut").value("TERMINE"));

        reset(rendezVousClient);
        when(rendezVousClient.reserver(any())).thenReturn(new RendezVousDTO(56L));
        appel(put("/api/admissions/" + a + "/discharge"), "MEDECIN", "{\"type\":\"DOMICILE\",\"creneauId\":8}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.statutRendezVous").value("PLANIFIE"));
    }

    @Test
    void laSortieSansCreneauNAppellePasMs3() throws Exception {
        long a = admettre("P001");
        sortie(a, "").andExpect(status().isCreated()).andExpect(jsonPath("$.statutRendezVous").value("A_PLANIFIER"));
        verifyNoInteractions(rendezVousClient);
        sortie(a, "").andExpect(status().isConflict()); // deja sorti
    }
}
