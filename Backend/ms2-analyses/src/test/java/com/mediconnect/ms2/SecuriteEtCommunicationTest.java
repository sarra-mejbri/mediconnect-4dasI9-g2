package com.mediconnect.ms2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediconnect.ms2.client.HospitalisationClient;
import com.mediconnect.ms2.consumer.AdmissionConsumer;
import com.mediconnect.ms2.dto.AdmissionDTO;
import com.mediconnect.ms2.entity.Analyse;
import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.enums.Priorite;
import com.mediconnect.ms2.enums.StatutDemande;
import com.mediconnect.ms2.repository.AnalyseRepository;
import com.mediconnect.ms2.repository.DemandeAnalyseRepository;
import com.mediconnect.ms2.repository.LaboratoireRepository;
import com.mediconnect.ms2.repository.ResultatRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Version finale de MS2 : roles Keycloak, OpenFeign vers MS6 et RabbitMQ (MS6 et RabbitMQ sont simules). */
@SpringBootTest
@AutoConfigureMockMvc
class SecuriteEtCommunicationTest {

    private static final String RESULTAT_CRITIQUE =
            "{\"valeurs\":{\"crp\":180},\"unite\":\"mg/L\",\"interpretation\":\"CRITIQUE\"}";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AdmissionConsumer consumer;
    @Autowired LaboratoireRepository laboratoires;
    @Autowired DemandeAnalyseRepository demandes;
    @Autowired AnalyseRepository analyses;
    @Autowired ResultatRepository resultats;
    @Autowired CircuitBreakerRegistry circuits;
    @MockBean RabbitTemplate rabbitTemplate;
    @MockBean HospitalisationClient hospitalisationClient;

    private long laboId;

    @BeforeEach
    void preparer() throws Exception {
        circuits.circuitBreaker("ms6").reset();
        resultats.deleteAll();
        analyses.deleteAll();
        demandes.deleteAll();
        laboratoires.deleteAll();
        laboId = creer("/api/labs", "ADMIN", "{\"nom\":\"Labo\",\"adresse\":\"1 rue A\",\"ville\":\"Tunis\"}");
    }

    // ---------------------------------------------------------------- outils

    private ResultActions appel(MockHttpServletRequestBuilder requete, String role, String body) throws Exception {
        requete.with(jwt().jwt(j -> j.claim("preferred_username", role.toLowerCase() + "1"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role)));
        if (body != null) requete.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(requete);
    }

    private JsonNode json(ResultActions r) throws Exception {
        return mapper.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private long creer(String url, String role, String body) throws Exception {
        return json(appel(post(url), role, body).andExpect(status().isCreated())).get("id").asLong();
    }

    private String corpsDemande(String patientId) {
        return "{\"patientId\":\"" + patientId + "\",\"medecinId\":\"M001\",\"datePrelevement\":\"2027-01-05T08:30:00\"}";
    }

    private long demande(String patientId) throws Exception {
        return creer("/api/lab-requests?laboratoireId=" + laboId, "MEDECIN", corpsDemande(patientId));
    }

    private long analyse(long demandeId) throws Exception {
        return creer("/api/lab-requests/" + demandeId + "/analyses", "MEDECIN", "{\"type\":\"CRP\"}");
    }

    private String admission(String eventId, String type) {
        return "{\"eventId\":\"" + eventId + "\",\"date\":\"2026-12-28T10:00:00\",\"admissionId\":4,"
                + "\"patientId\":\"P004\",\"type\":\"" + type + "\"}";
    }

    // ---------------------------------------------------------------- Keycloak

    @Test
    void sansToken401EtMauvaisRole403() throws Exception {
        mvc.perform(get("/api/labs")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        long a = analyse(demande("P001"));
        String creation = "/api/lab-requests?laboratoireId=" + laboId;
        appel(post(creation), "PATIENT", corpsDemande("P001")).andExpect(status().isForbidden());
        appel(post(creation), "LABORANTIN", corpsDemande("P001")).andExpect(status().isForbidden());
        appel(post("/api/analyses/" + a + "/result"), "MEDECIN", RESULTAT_CRITIQUE).andExpect(status().isForbidden());
        appel(delete("/api/labs/" + laboId), "MEDECIN", null).andExpect(status().isForbidden());
        appel(get("/api/lab-requests"), "PHARMACIEN", null).andExpect(status().isForbidden());
        appel(get("/api/labs"), "PATIENT", null).andExpect(status().isOk());
    }

    @Test
    void unPatientNeVoitQueSesDonnees() throws Exception {
        long mienne = demande("P001"), autre = demande("P002");
        long monAnalyse = analyse(mienne), autreAnalyse = analyse(autre);

        // patient1 = P001 : meme en demandant P002, il ne recoit que ses demandes
        appel(get("/api/lab-requests?patientId=P002"), "PATIENT", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].patientId").value("P001"));
        appel(get("/api/lab-requests/" + mienne), "PATIENT", null).andExpect(status().isOk());
        appel(get("/api/analyses/" + monAnalyse), "PATIENT", null).andExpect(status().isOk());

        appel(get("/api/lab-requests/" + autre), "PATIENT", null).andExpect(status().isForbidden());
        appel(get("/api/lab-requests/" + autre + "/analyses"), "PATIENT", null).andExpect(status().isForbidden());
        appel(get("/api/analyses/" + autreAnalyse), "PATIENT", null).andExpect(status().isForbidden());
        appel(get("/api/analyses/" + autreAnalyse + "/result"), "PATIENT", null).andExpect(status().isForbidden());
        appel(get("/api/analyses/results"), "PATIENT", null).andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- OpenFeign (MS2 -> MS6)

    @Test
    void patientHospitaliseDonnePrioriteUrgente() throws Exception {
        when(hospitalisationClient.chercherAdmissions("P001", "EN_COURS"))
                .thenReturn(List.of(new AdmissionDTO(1L, "URGENCE")));
        String url = "/api/lab-requests?laboratoireId=" + laboId;
        appel(post(url), "MEDECIN", corpsDemande("P001")).andExpect(jsonPath("$.priorite").value("URGENTE"));
        appel(post(url), "MEDECIN", corpsDemande("P002")).andExpect(jsonPath("$.priorite").value("NORMALE"));
    }

    @Test
    void siMs6EstArreteLaDemandeEstCreeeEnPrioriteNormale() throws Exception {
        when(hospitalisationClient.chercherAdmissions(anyString(), anyString()))
                .thenThrow(new RuntimeException("MS6 arrete"));
        appel(post("/api/lab-requests?laboratoireId=" + laboId), "MEDECIN", corpsDemande("P001"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priorite").value("NORMALE"));
    }

    // ---------------------------------------------------------------- Resilience4j

    @Test
    void leCircuitSOuvreEtMs6NEstPlusAppele() throws Exception {
        when(hospitalisationClient.chercherAdmissions(anyString(), anyString()))
                .thenThrow(new RuntimeException("MS6 arrete"));
        demande("P001"); // 2 essais
        demande("P001"); // 2 essais -> 4 echecs
        assertThat(circuits.circuitBreaker("ms6").getState()).isEqualTo(CircuitBreaker.State.OPEN);

        // Circuit ouvert : la demande est creee, sans nouvel appel a MS6
        demande("P001");
        verify(hospitalisationClient, times(4)).chercherAdmissions("P001", "EN_COURS");
    }

    // ---------------------------------------------------------------- DTO et validation

    @Test
    void lesDonneesInvalidesDonnentUnProblemDetail400() throws Exception {
        appel(post("/api/lab-requests?laboratoireId=" + laboId), "MEDECIN", "{\"patientId\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Données invalides"))
                .andExpect(jsonPath("$.champs.patientId").exists())
                .andExpect(jsonPath("$.champs.datePrelevement").exists());
        appel(post("/api/lab-requests"), "MEDECIN", corpsDemande("P001")).andExpect(status().isBadRequest());
        appel(get("/api/lab-requests/999999"), "MEDECIN", null).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- RabbitMQ : producteur

    @Test
    void unResultatEstPublieDansLesQuatreQueues() throws Exception {
        long d = demande("P001"), a = analyse(d);
        appel(post("/api/analyses/" + a + "/result"), "LABORANTIN", RESULTAT_CRITIQUE).andExpect(status().isCreated());

        Set<String> eventIds = new HashSet<>();
        for (String queue : List.of("resultatDisponible.ms3", "resultatDisponible.ms4",
                "resultatDisponible.ms6", "resultatDisponible.ms7")) {
            ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
            verify(rabbitTemplate).convertAndSend(eq(queue), message.capture());
            JsonNode evenement = mapper.readTree((String) message.getValue());
            assertThat(evenement.get("demandeId").asLong()).isEqualTo(d);
            assertThat(evenement.get("patientId").asText()).isEqualTo("P001");
            assertThat(evenement.get("interpretation").asText()).isEqualTo("CRITIQUE");
            eventIds.add(evenement.get("eventId").asText());
        }
        assertThat(eventIds).hasSize(1);

        // Deuxieme resultat refuse (409) : aucun nouvel evenement
        appel(post("/api/analyses/" + a + "/result"), "LABORANTIN", RESULTAT_CRITIQUE).andExpect(status().isConflict());
        verify(rabbitTemplate, times(4)).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void siRabbitMqEstArreteLeResultatEstQuandMemeEnregistre() throws Exception {
        doThrow(new AmqpConnectException(new RuntimeException("arrete")))
                .when(rabbitTemplate).convertAndSend(anyString(), any(Object.class));
        long a = analyse(demande("P001"));
        appel(post("/api/analyses/" + a + "/result"), "LABORANTIN", RESULTAT_CRITIQUE).andExpect(status().isCreated());
        appel(get("/api/analyses/" + a + "/result"), "PATIENT", null).andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- RabbitMQ : consommateur

    @Test
    void uneAdmissionEnUrgenceCreeUnSeulBilanDEntree() {
        consumer.recevoirAdmissionCreee(admission("evt-1", "URGENCE"));
        consumer.recevoirAdmissionCreee(admission("evt-1", "URGENCE")); // meme message recu deux fois

        List<DemandeAnalyse> creees = demandes.findByPatientId("P004");
        assertThat(creees).hasSize(1);
        assertThat(creees.get(0).getPriorite()).isEqualTo(Priorite.URGENTE);
        assertThat(creees.get(0).getStatut()).isEqualTo(StatutDemande.EN_ATTENTE);
        List<Analyse> bilan = analyses.findByDemande_Id(creees.get(0).getId());
        assertThat(bilan).hasSize(1);
    }

    @Test
    void lesAutresMessagesSontIgnoresSansErreur() {
        consumer.recevoirAdmissionCreee(admission("evt-2", "PROGRAMMEE"));
        consumer.recevoirAdmissionCreee("pas du json");
        consumer.recevoirAdmissionCreee("{\"type\":\"URGENCE\"}"); // patientId manquant
        assertThat(demandes.findAll()).isEmpty();
    }
}
