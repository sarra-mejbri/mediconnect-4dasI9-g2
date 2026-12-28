package org.example.rendezvous_mediconnect;

import feign.RequestTemplate;
import org.example.rendezvous_mediconnect.client.TreatmentClient;
import org.example.rendezvous_mediconnect.client.TreatmentDto;
import org.example.rendezvous_mediconnect.config.FeignTokenInterceptor;
import org.example.rendezvous_mediconnect.config.SecurityConfig;
import org.example.rendezvous_mediconnect.consumer.ResultatConsumer;
import org.example.rendezvous_mediconnect.domain.Creneau;
import org.example.rendezvous_mediconnect.domain.Medecin;
import org.example.rendezvous_mediconnect.repository.CreneauRepository;
import org.example.rendezvous_mediconnect.repository.DemandeRendezVousRepository;
import org.example.rendezvous_mediconnect.repository.MedecinRepository;
import org.example.rendezvous_mediconnect.repository.RendezVousRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests d'integration de MS3 : vraie application Spring, base H2, RabbitMQ et MS4 simules. */
@SpringBootTest
@AutoConfigureMockMvc
class RendezVousApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JsonMapper mapper;
    @Autowired MedecinRepository medecins;
    @Autowired CreneauRepository creneaux;
    @Autowired RendezVousRepository rendezVous;
    @Autowired DemandeRendezVousRepository demandes;
    @Autowired ResultatConsumer consumer;
    @Autowired FeignTokenInterceptor feignInterceptor;
    @Autowired List<Queue> queues;
    @MockitoBean RabbitTemplate rabbitTemplate;
    @MockitoBean TreatmentClient treatmentClient;

    private Medecin medecin;
    private Creneau creneau;

    @BeforeEach
    void preparerLaBase() {
        rendezVous.deleteAll();
        creneaux.deleteAll();
        medecins.deleteAll();
        demandes.deleteAll();
        medecin = medecins.save(new Medecin("medecin1", "Dr Sami Ben Ali", "Cardiologie", "Tunis"));
        LocalDateTime debut = LocalDate.now().plusDays(7).atTime(9, 0);
        creneau = creneaux.save(new Creneau(debut, debut.plusMinutes(30), medecin));
    }

    // ---------------------------------------------------------------- outils

    /** Appel avec le jeton de "patient1", "medecin1", "admin1"... (le role est deduit du nom) */
    private ResultActions appel(MockHttpServletRequestBuilder requete, String username, String body) throws Exception {
        String role = "ROLE_" + username.replaceAll("\\d+$", "").toUpperCase();
        requete.with(jwt().jwt(j -> j.claim("preferred_username", username))
                .authorities(new SimpleGrantedAuthority(role)));
        if (body != null) requete.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(requete);
    }

    private ResultActions reserver(String username, String patientId) throws Exception {
        return appel(post("/api/appointments"), username, "{\"creneauId\":" + creneau.getId()
                + ",\"patientId\":\"" + patientId + "\",\"motif\":\"Consultation\"}");
    }

    private long rdv(String username, String patientId) throws Exception {
        String json = reserver(username, patientId).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }

    private JsonNode message(String queue) {
        ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(eq(queue), message.capture());
        return mapper.readTree((String) message.getValue());
    }

    private void resultat(String eventId, String interpretation) {
        consumer.recevoirResultatDisponible("{\"eventId\":\"" + eventId + "\",\"date\":\"2026-12-28T10:00:00\","
                + "\"demandeId\":2,\"patientId\":\"P001\",\"interpretation\":\"" + interpretation + "\"}");
    }

    // ---------------------------------------------------------------- securite

    @Test
    void sansJeton_401_problemDetails() throws Exception {
        for (String url : List.of("/api/appointments", "/api/doctors", "/api/slots/1")) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(401));
        }
    }

    @Test
    void swaggerEtActuatorOuverts_avecBoutonAuthorize() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes['bearer-jwt'].scheme").value("bearer"));
        mvc.perform(get("/actuator/info")).andExpect(status().isOk());
    }

    @Test
    void mauvaisRole_403() throws Exception {
        appel(get("/api/appointments"), "laborantin1", null).andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        appel(get("/api/appointments/requests"), "patient1", null).andExpect(status().isForbidden());
        appel(post("/api/doctors"), "patient1",
                "{\"userId\":\"medecin2\",\"nom\":\"Dr B\",\"specialite\":\"ORL\",\"ville\":\"Sfax\"}")
                .andExpect(status().isForbidden());
        appel(delete("/api/slots/" + creneau.getId()), "medecin1", null).andExpect(status().isForbidden());
        long id = rdv("patient1", "P001");
        appel(patch("/api/appointments/" + id + "/status"), "patient1", "{\"statut\":\"CONFIRME\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void seulsLesRolesDuClientGatewaySontLus() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
                .claim("sub", "uuid")
                .claim("realm_access", Map.of("roles", List.of("ADMIN")))
                .claim("resource_access", Map.of(
                        "mediconnect-web", Map.of("roles", List.of("MEDECIN")),
                        "mediconnect-gateway", Map.of("roles", List.of("PATIENT"))))
                .build();
        assertThat(new SecurityConfig().jwtAuthenticationConverter().convert(jwt).getAuthorities())
                .extracting("authority").contains("ROLE_PATIENT").doesNotContain("ROLE_ADMIN", "ROLE_MEDECIN");
    }

    // ---------------------------------------------------------------- reservation

    @Test
    void patientReservePourLuiMeme_201_etCreneauOccupe() throws Exception {
        reserver("patient1", "P001").andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientId").value("P001"))
                .andExpect(jsonPath("$.statut").value("RESERVE"));
        reserver("medecin1", "P002").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ce créneau est déjà réservé."));
    }

    @Test
    void patientNeReservePasPourUnAutre_403() throws Exception {
        reserver("patient1", "P002").andExpect(status().isForbidden());
        assertThat(rendezVous.count()).isZero();
        verify(rabbitTemplate, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void medecinReservePourSonPatient_commeLeFaitMs6() throws Exception {
        reserver("medecin1", "P002").andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void chacunNeVoitQueSesRendezVous() throws Exception {
        long id = rdv("patient1", "P001");
        for (String autorise : List.of("patient1", "medecin1", "admin1")) {
            appel(get("/api/appointments"), autorise, null).andExpect(jsonPath("$.length()").value(1));
            appel(get("/api/appointments/" + id), autorise, null).andExpect(status().isOk());
        }
        for (String autre : List.of("patient2", "medecin2")) {
            appel(get("/api/appointments"), autre, null).andExpect(jsonPath("$.length()").value(0));
            appel(get("/api/appointments/" + id), autre, null).andExpect(status().isForbidden());
            appel(patch("/api/appointments/" + id + "/cancel"), autre, null).andExpect(status().isForbidden());
        }
    }

    @Test
    void confirmerModifierPuisAnnuler_libereLeCreneau() throws Exception {
        long id = rdv("patient1", "P001");
        appel(patch("/api/appointments/" + id + "/status"), "medecin1", "{\"statut\":\"CONFIRME\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("CONFIRME"));
        appel(put("/api/appointments/" + id), "patient1", "{\"motif\":\"Contrôle\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.motif").value("Contrôle"));
        // Pas encore passe : la consultation ne peut pas etre marquee comme faite
        appel(patch("/api/appointments/" + id + "/status"), "medecin1", "{\"statut\":\"HONORE\"}")
                .andExpect(status().isConflict());
        appel(patch("/api/appointments/" + id + "/cancel"), "patient1", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("ANNULE"));
        reserver("patient1", "P001").andExpect(status().isCreated());
    }

    @Test
    void erreurs400Et404_problemDetails() throws Exception {
        appel(post("/api/appointments"), "patient1", "{\"creneauId\":1,\"patientId\":\"P001\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.champs.motif").exists());
        appel(post("/api/appointments"), "patient1", "{pas du json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requête illisible"));
        appel(get("/api/appointments/abc"), "patient1", null).andExpect(status().isBadRequest());
        appel(post("/api/slots"), "medecin1",
                "{\"debut\":\"2090-01-01T09:00:00\",\"fin\":\"2090-01-01T09:30:00\"}").andExpect(status().isBadRequest());
        appel(get("/api/appointments/999999"), "patient1", null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").exists()).andExpect(jsonPath("$.instance").value("/api/appointments/999999"));
    }

    @Test
    void medecinsEtCreneaux() throws Exception {
        appel(get("/api/doctors?specialite=cardio&ville=tunis"), "patient1", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].userId").value("medecin1"));
        String slots = "/api/doctors/" + medecin.getId() + "/slots";
        appel(get(slots), "patient1", null).andExpect(jsonPath("$[0].disponible").value(true));
        appel(post(slots), "medecin1", "{\"debut\":\"2090-01-01T09:00:00\",\"fin\":\"2090-01-01T09:30:00\"}")
                .andExpect(status().isCreated());
        appel(post(slots), "medecin1", "{\"debut\":\"2090-01-01T09:15:00\",\"fin\":\"2090-01-01T09:45:00\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void unMedecinNeGereQueSaFicheEtSesCreneaux() throws Exception {
        String fiche1 = "{\"userId\":\"medecin1\",\"nom\":\"Dr Sami\",\"specialite\":\"Cardiologie\",\"ville\":\"Tunis\"}";
        String fiche2 = fiche1.replace("medecin1", "medecin2");
        String horaire = "{\"debut\":\"2090-01-01T09:00:00\",\"fin\":\"2090-01-01T09:30:00\"}";
        String url = "/api/doctors/" + medecin.getId();
        String slot = "/api/slots/" + creneau.getId();

        appel(put(url), "medecin2", fiche1).andExpect(status().isForbidden());
        appel(put(url), "medecin2", fiche2).andExpect(status().isForbidden());
        appel(put(url), "medecin1", fiche2).andExpect(status().isForbidden());
        appel(post("/api/doctors"), "medecin1", fiche2).andExpect(status().isForbidden());
        appel(post(url + "/slots"), "medecin2", horaire).andExpect(status().isForbidden());
        appel(post("/api/slots?doctorId=" + medecin.getId()), "medecin2", horaire).andExpect(status().isForbidden());
        appel(put(slot), "medecin2", horaire).andExpect(status().isForbidden());

        appel(put(url), "medecin1", fiche1).andExpect(status().isOk());
        appel(put(slot), "medecin1", horaire).andExpect(status().isOk());
        appel(put(url), "admin1", fiche1).andExpect(status().isOk());
        appel(post("/api/doctors"), "medecin2", fiche2).andExpect(status().isCreated());
    }

    // ---------------------------------------------------------------- RabbitMQ

    @Test
    void messagesConformesAuContrat() throws Exception {
        long id = rdv("patient1", "P001");
        for (String queue : List.of("rendezVousReserve.ms4", "rendezVousReserve.ms7")) {
            JsonNode m = message(queue);
            assertThat(m.propertyNames()).containsExactlyInAnyOrder("eventId", "date", "rdvId", "patientId", "medecinId", "debut");
            assertThat(m.get("rdvId").asLong()).isEqualTo(id);
            assertThat(m.get("patientId").asString()).isEqualTo("P001");
            assertThat(m.get("medecinId").asString()).isEqualTo("M001");
            assertThat(LocalDateTime.parse(m.get("debut").asString())).isEqualTo(creneau.getDebut());
            LocalDateTime.parse(m.get("date").asString());
        }
        appel(delete("/api/appointments/" + id), "patient1", null).andExpect(status().isOk());
        for (String queue : List.of("rendezVousAnnule.ms4", "rendezVousAnnule.ms7")) {
            assertThat(message(queue).propertyNames())
                    .containsExactlyInAnyOrder("eventId", "date", "rdvId", "patientId");
        }
    }

    @Test
    void rabbitMqArrete_laReservationResteEnregistree() throws Exception {
        doThrow(new AmqpConnectException(new RuntimeException("arrete")))
                .when(rabbitTemplate).convertAndSend(anyString(), any(Object.class));
        reserver("patient1", "P001").andExpect(status().isCreated());
        assertThat(rendezVous.count()).isEqualTo(1);
    }

    @Test
    void ms3NeDeclareQueSaQueue() {
        assertThat(queues).extracting(Queue::getName).containsExactly("resultatDisponible.ms3");
        assertThat(queues.get(0).isDurable()).isTrue();
    }

    @Test
    void resultatCritique_creeUneSeuleDemandePrioritaire() throws Exception {
        resultat("e1", "CRITIQUE");
        resultat("e1", "CRITIQUE"); // meme message recu deux fois
        resultat("e2", "NORMAL");
        consumer.recevoirResultatDisponible("pas du json");
        consumer.recevoirResultatDisponible("{\"interpretation\":\"CRITIQUE\"}");
        for (String username : List.of("medecin1", "admin1")) {
            appel(get("/api/appointments/requests"), username, null).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].patientId").value("P001"))
                    .andExpect(jsonPath("$[0].demandeAnalyseId").value(2))
                    .andExpect(jsonPath("$[0].motif").value("Résultat d'analyse critique"))
                    .andExpect(jsonPath("$[0].prioritaire").value(true))
                    .andExpect(jsonPath("$[0].date").value("2026-12-28T10:00:00"));
        }
    }

    @Test
    void demandeTraitee_quitteLaListeMaisResteEnBase() throws Exception {
        resultat("e1", "CRITIQUE");
        String url = "/api/appointments/requests/" + demandes.findAll().get(0).getId() + "/done";
        appel(patch(url), "patient1", null).andExpect(status().isForbidden());
        appel(get("/api/appointments/requests"), "medecin1", null).andExpect(jsonPath("$.length()").value(1));

        appel(patch(url), "medecin1", null).andExpect(status().isNoContent());
        resultat("e1", "CRITIQUE"); // message renvoye : la demande traitee ne revient pas
        appel(get("/api/appointments/requests"), "medecin1", null).andExpect(jsonPath("$.length()").value(0));
        assertThat(demandes.count()).isEqualTo(1);
        appel(patch("/api/appointments/requests/999999/done"), "admin1", null).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- OpenFeign

    @Test
    void traitementsLusDansMs4_etRepliSiMs4Arrete() throws Exception {
        String url = "/api/appointments/patient/P001/treatments";
        when(treatmentClient.getTreatmentsByPatient("P001"))
                .thenReturn(List.of(new TreatmentDto(1L, "P001", "M001", LocalDate.now(), null, "EN_COURS")));
        appel(get(url), "patient1", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.traitements[0].medecinId").value("M001"));
        appel(get(url), "patient2", null).andExpect(status().isForbidden());

        when(treatmentClient.getTreatmentsByPatient("P001")).thenThrow(new RuntimeException("arrete"));
        appel(get(url), "medecin1", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.traitements.length()").value(0))
                .andExpect(jsonPath("$.message").value("Traitements indisponibles"));
    }

    @Test
    void leJetonEstTransmisAMs4() {
        MockHttpServletRequest requete = new MockHttpServletRequest();
        requete.addHeader("Authorization", "Bearer abc");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(requete));
        try {
            RequestTemplate template = new RequestTemplate();
            feignInterceptor.apply(template);
            assertThat(template.headers().get("Authorization")).containsExactly("Bearer abc");
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }
}
