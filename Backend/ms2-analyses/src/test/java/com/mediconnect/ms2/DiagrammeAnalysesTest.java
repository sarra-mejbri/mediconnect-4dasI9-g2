package com.mediconnect.ms2;

import com.jayway.jsonpath.JsonPath;
import com.mediconnect.ms2.client.HospitalisationClient;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifie les 4 entites, les 3 enums et les multiplicites du diagramme de classes. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:diagdb",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.sql.init.mode=never"
})
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // la securite est testee dans SecuriteEtCommunicationTest
class DiagrammeAnalysesTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    RabbitTemplate rabbitTemplate;

    @MockBean
    HospitalisationClient hospitalisationClient; // liste vide = patient non hospitalise

    private Long postId(String url, String json) throws Exception {
        String body = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void parcoursComplet() throws Exception {
        Long labId = postId("/api/labs",
                "{\"nom\":\"Labo Test\",\"adresse\":\"1 rue A\",\"ville\":\"Tunis\"}");

        // Laboratoire 1 --- 0..* DemandeAnalyse ; statut EN_ATTENTE et priorite NORMALE par defaut
        String demandeJson = "{\"patientId\":\"P001\",\"medecinId\":\"M001\",\"datePrelevement\":\"2026-12-10T08:30:00\"}";
        String rep = mvc.perform(post("/api/lab-requests").param("laboratoireId", labId.toString())
                        .contentType(MediaType.APPLICATION_JSON).content(demandeJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.priorite").value("NORMALE"))
                .andExpect(jsonPath("$.laboratoireId").value(labId))
                .andReturn().getResponse().getContentAsString();
        Long demandeId = ((Number) JsonPath.read(rep, "$.id")).longValue();

        // Laboratoire inexistant -> 404, donnees invalides -> 400
        mvc.perform(post("/api/lab-requests").param("laboratoireId", "999")
                .contentType(MediaType.APPLICATION_JSON).content(demandeJson)).andExpect(status().isNotFound());
        mvc.perform(post("/api/lab-requests").param("laboratoireId", labId.toString())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"patientId\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champs.medecinId").exists());

        // 1..* : pas de passage a PRELEVEE sans analyse -> 409
        String prelevee = demandeJson.replace("}", ",\"statut\":\"PRELEVEE\",\"priorite\":\"URGENTE\"}");
        mvc.perform(put("/api/lab-requests/" + demandeId).contentType(MediaType.APPLICATION_JSON).content(prelevee))
                .andExpect(status().isConflict());

        // DemandeAnalyse 1 --- 1..* Analyse
        Long analyseId = postId("/api/lab-requests/" + demandeId + "/analyses",
                "{\"type\":\"Glycemie a jeun\",\"description\":\"Dosage du glucose\"}");
        mvc.perform(get("/api/lab-requests/" + demandeId + "/analyses"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].demandeId").value(demandeId));

        mvc.perform(put("/api/lab-requests/" + demandeId).contentType(MediaType.APPLICATION_JSON).content(prelevee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("PRELEVEE"))
                .andExpect(jsonPath("$.priorite").value("URGENTE"));

        // Derniere analyse d'une demande lancee -> 409
        mvc.perform(delete("/api/analyses/" + analyseId)).andExpect(status().isConflict());

        // Filtres
        mvc.perform(get("/api/lab-requests").param("patientId", "P001").param("statut", "PRELEVEE"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/labs/" + labId + "/lab-requests")).andExpect(jsonPath("$.length()").value(1));

        // Analyse 1 --- 0..1 Resultat (valeurs en JSON)
        String resultatJson = "{\"valeurs\":{\"glycemie\":1.05},\"unite\":\"g/L\",\"interpretation\":\"NORMAL\"}";
        mvc.perform(post("/api/analyses/" + analyseId + "/result")
                        .contentType(MediaType.APPLICATION_JSON).content(resultatJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valeurs.glycemie").value(1.05))
                .andExpect(jsonPath("$.analyseId").value(analyseId))
                .andExpect(jsonPath("$.dateResultat").exists());
        mvc.perform(post("/api/analyses/" + analyseId + "/result")
                .contentType(MediaType.APPLICATION_JSON).content(resultatJson)).andExpect(status().isConflict());
        mvc.perform(put("/api/analyses/" + analyseId + "/result").contentType(MediaType.APPLICATION_JSON)
                        .content(resultatJson.replace("NORMAL", "CRITIQUE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interpretation").value("CRITIQUE"));
        mvc.perform(get("/api/analyses/results")).andExpect(jsonPath("$.length()").value(1));

        // Un labo avec des demandes ne peut pas etre supprime -> 409
        mvc.perform(delete("/api/labs/" + labId)).andExpect(status().isConflict());

        // Suppression de la demande : analyses et resultat partent avec (cascade)
        mvc.perform(delete("/api/lab-requests/" + demandeId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/analyses/" + analyseId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/analyses/results")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/api/labs/" + labId)).andExpect(status().isNoContent());

        // Swagger publie les nouvelles routes
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/lab-requests']").exists())
                .andExpect(jsonPath("$.paths['/api/analyses/{analyseId}/result']").exists());
    }
}
