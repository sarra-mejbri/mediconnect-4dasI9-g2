package tn.esprit.traitements;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests d'integration de MS4 (meme principe que CandidatApiIntegrationTest de l'atelier) :
 * vraie application Spring, base H2, requetes HTTP simulees avec MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TraitementApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    /** Token simule d'un patient (preferred_username = patient1 -> P001) */
    private static RequestPostProcessor patient1() {
        return jwt().jwt(j -> j.claim("preferred_username", "patient1"))
                .authorities(new SimpleGrantedAuthority("ROLE_PATIENT"));
    }

    private static String traitement(String patientId) {
        LocalDate aujourdhui = LocalDate.now();
        return """
                {"patientId":"%s","medecinId":"M001","dateDebut":"%s","dateFin":"%s"}
                """.formatted(patientId, aujourdhui, aujourdhui.plusDays(3));
    }

    private long postEtLireId(String url, String body) throws Exception {
        String json = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(json);
        return node.get("id").asLong();
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void creerUnTraitementEtLeLire() throws Exception {
        long id = postEtLireId("/api/treatments", traitement("P001"));

        mvc.perform(get("/api/treatments/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value("P001"))
                .andExpect(jsonPath("$.medecinId").value("M001"))
                .andExpect(jsonPath("$.statut").value("EN_COURS"));
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void ajouterUnePrescriptionGenereLesPrises() throws Exception {
        long traitementId = postEtLireId("/api/treatments", traitement("P001"));
        long prescriptionId = postEtLireId("/api/treatments/" + traitementId + "/prescriptions", """
                {"medicamentId":3,"posologie":"1 comprime","frequenceParJour":2,"heuresPrise":"08:00,20:00"}
                """);

        // MS1 n'est pas lance pendant les tests : la prescription est renvoyee sans le medicament (repli Feign)
        mvc.perform(get("/api/prescriptions/" + prescriptionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.traitementId").value(traitementId))
                .andExpect(jsonPath("$.medicament").doesNotExist());

        // 3 jours entiers a venir x 2 heures = au moins 6 prises PREVUE
        mvc.perform(get("/api/prescriptions/" + prescriptionId + "/intakes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$[0].statut").value("PREVUE"));
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void donneesInvalidesRenvoient400() throws Exception {
        mvc.perform(post("/api/treatments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"\",\"medecinId\":\"M001\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champs.patientId").exists())
                .andExpect(jsonPath("$.champs.dateDebut").exists());
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void identifiantInconnuRenvoie404() throws Exception {
        // Format Problem Details (RFC 9457)
        mvc.perform(get("/api/treatments/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Ressource introuvable"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/api/treatments/999"));
        mvc.perform(get("/api/intakes/999")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "PATIENT")
    void unPatientNePeutPasCreerDeTraitement() throws Exception {
        mvc.perform(post("/api/treatments").contentType(MediaType.APPLICATION_JSON).content(traitement("P001")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unPatientNeVoitQueSesPropresTraitements() throws Exception {
        long autrePatient = creerCommeMedecin(traitement("P002"));
        creerCommeMedecin(traitement("P001"));

        // La liste est filtree sur P001 meme si on demande un autre patient
        mvc.perform(get("/api/treatments").param("patientId", "P002").with(patient1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].patientId").value("P001"));

        // Le traitement d'un autre patient est refuse
        mvc.perform(get("/api/treatments/" + autrePatient).with(patient1()))
                .andExpect(status().isForbidden());
    }

    @Test
    void sansTokenRenvoie401() throws Exception {
        mvc.perform(get("/api/treatments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Non authentifié"));
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void dateDeFinAvantDebutRenvoie409() throws Exception {
        LocalDate aujourdhui = LocalDate.now();
        mvc.perform(post("/api/treatments").contentType(MediaType.APPLICATION_JSON).content("""
                        {"patientId":"P001","medecinId":"M001","dateDebut":"%s","dateFin":"%s"}
                        """.formatted(aujourdhui, aujourdhui.minusDays(2))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Règle métier non respectée"));
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void pasDePrescriptionDansUnTraitementTermine() throws Exception {
        LocalDate aujourdhui = LocalDate.now();
        long id = postEtLireId("/api/treatments", """
                {"patientId":"P001","medecinId":"M001","dateDebut":"%s","dateFin":"%s","statut":"TERMINE"}
                """.formatted(aujourdhui.minusDays(10), aujourdhui.minusDays(5)));

        mvc.perform(post("/api/treatments/" + id + "/prescriptions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicamentId\":3,\"posologie\":\"1 comprime\",\"frequenceParJour\":1,\"heuresPrise\":\"08:00\"}"))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------ regles metier sur les statuts

    private static String prise(LocalDateTime datePrevue, String statut) {
        return """
                {"datePrevue":"%s","statut":"%s"}
                """.formatted(datePrevue.withNano(0), statut);
    }

    /** Traitement EN_COURS + une prescription, renvoie l'id de la prescription */
    private long prescriptionEnCours(long traitementId) throws Exception {
        return postEtLireId("/api/treatments/" + traitementId + "/prescriptions", """
                {"medicamentId":3,"posologie":"1 comprime","frequenceParJour":1,"heuresPrise":"08:00"}
                """);
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void unTraitementTermineNePeutPasRedevenirEnCours() throws Exception {
        LocalDate aujourdhui = LocalDate.now();
        long id = postEtLireId("/api/treatments", """
                {"patientId":"P001","medecinId":"M001","dateDebut":"%s","dateFin":"%s","statut":"TERMINE"}
                """.formatted(aujourdhui.minusDays(10), aujourdhui.minusDays(5)));

        mvc.perform(put("/api/treatments/" + id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"patientId":"P001","medecinId":"M001","dateDebut":"%s","dateFin":"%s","statut":"EN_COURS"}
                        """.formatted(aujourdhui.minusDays(10), aujourdhui.minusDays(5))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("terminé")));
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void onNeConfirmePasUnePriseFuture() throws Exception {
        long prescriptionId = prescriptionEnCours(postEtLireId("/api/treatments", traitement("P001")));
        long priseId = postEtLireId("/api/prescriptions/" + prescriptionId + "/intakes",
                prise(LocalDateTime.now().plusDays(2), "PREVUE"));

        mvc.perform(put("/api/intakes/" + priseId).contentType(MediaType.APPLICATION_JSON)
                        .content(prise(LocalDateTime.now().plusDays(2), "CONFIRMEE")))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void unePriseConfirmeeNeRedevientPasOubliee() throws Exception {
        long prescriptionId = prescriptionEnCours(postEtLireId("/api/treatments", traitement("P001")));
        LocalDateTime ilYaUneHeure = LocalDateTime.now().minusHours(1);
        long priseId = postEtLireId("/api/prescriptions/" + prescriptionId + "/intakes", prise(ilYaUneHeure, "PREVUE"));

        mvc.perform(put("/api/intakes/" + priseId).contentType(MediaType.APPLICATION_JSON)
                        .content(prise(ilYaUneHeure, "CONFIRMEE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"));

        mvc.perform(put("/api/intakes/" + priseId).contentType(MediaType.APPLICATION_JSON)
                        .content(prise(ilYaUneHeure, "OUBLIEE")))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "MEDECIN")
    void lesPrisesDUnTraitementAnnuleSontFigees() throws Exception {
        LocalDate aujourdhui = LocalDate.now();
        long traitementId = postEtLireId("/api/treatments", traitement("P001"));
        long prescriptionId = prescriptionEnCours(traitementId);
        LocalDateTime ilYaUneHeure = LocalDateTime.now().minusHours(1);
        long priseId = postEtLireId("/api/prescriptions/" + prescriptionId + "/intakes", prise(ilYaUneHeure, "PREVUE"));

        // EN_COURS -> ANNULE est autorise
        mvc.perform(put("/api/treatments/" + traitementId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"patientId":"P001","medecinId":"M001","dateDebut":"%s","dateFin":"%s","statut":"ANNULE"}
                        """.formatted(aujourdhui, aujourdhui.plusDays(3))))
                .andExpect(status().isOk());

        mvc.perform(put("/api/intakes/" + priseId).contentType(MediaType.APPLICATION_JSON)
                        .content(prise(ilYaUneHeure, "CONFIRMEE")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("annulé")));
    }

    private long creerCommeMedecin(String body) throws Exception {
        String json = mvc.perform(post("/api/treatments")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MEDECIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }
}
