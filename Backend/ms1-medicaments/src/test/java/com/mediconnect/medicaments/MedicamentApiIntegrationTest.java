package com.mediconnect.medicaments;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediconnect.medicaments.client.PrevisionClient;
import com.mediconnect.medicaments.consumer.PrescriptionConsumer;
import com.mediconnect.medicaments.dto.PrevisionDTO;
import com.mediconnect.medicaments.entity.Medicament;
import com.mediconnect.medicaments.entity.Pharmacie;
import com.mediconnect.medicaments.entity.Stock;
import com.mediconnect.medicaments.repository.*;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tests d'integration de MS1 : vraie application Spring, base H2, RabbitMQ et MS7 simules. */
@SpringBootTest
@AutoConfigureMockMvc
class MedicamentApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired PharmacieRepository pharmacies;
    @Autowired MedicamentRepository medicaments;
    @Autowired StockRepository stocks;
    @Autowired ReservationRepository reservations;
    @Autowired PrescriptionConsumer consumer;
    @MockBean RabbitTemplate rabbitTemplate;
    @MockBean PrevisionClient previsionClient;

    Pharmacie pharmacie;
    Medicament medicament;

    @BeforeEach
    void preparerLaBase() {
        reservations.deleteAll();
        stocks.deleteAll();
        pharmacies.deleteAll();
        medicaments.deleteAll();
        pharmacie = pharmacies.save(new Pharmacie(null, "Centrale", "Rue 1", "Tunis", "71", List.of()));
        medicament = medicaments.save(new Medicament(null, "Doliprane", "500mg", "Comprime", false, List.of()));
    }

    private Stock stock(int quantite, int seuil) {
        return stocks.save(new Stock(null, quantite, seuil, null, pharmacie, medicament, List.of()));
    }

    private ResultActions appel(MockHttpServletRequestBuilder requete, String role, String body) throws Exception {
        requete.with(jwt().jwt(j -> j.claim("preferred_username", role.toLowerCase() + "1"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role)));
        if (body != null) requete.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(requete);
    }

    private long reserver(Stock s, String patientId, int quantite) throws Exception {
        String reponse = appel(post("/api/reservations/add/" + s.getId()), "ADMIN",
                "{\"patientId\":\"" + patientId + "\",\"quantite\":" + quantite + "}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(reponse).get("id").asLong();
    }

    private JsonNode evenement(String queue) throws Exception {
        ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(eq(queue), message.capture());
        JsonNode e = mapper.readTree((String) message.getValue());
        assertThat(e.get("eventId").asText()).hasSize(36);
        assertThat(e.get("date").asText()).isNotBlank();
        assertThat(e.get("medicamentId").asLong()).isEqualTo(medicament.getId());
        assertThat(e.get("pharmacieId").asLong()).isEqualTo(pharmacie.getId());
        return e;
    }

    // ---------------------------------------------------------------- Keycloak

    @Test
    void sansToken401EtMauvaisRole403() throws Exception {
        for (String url : new String[]{"/api/medications/all", "/api/pharmacies/all", "/api/stocks/all", "/api/reservations/all"}) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
            appel(get(url), "INCONNU", null).andExpect(status().isForbidden());
        }
        appel(post("/api/medications/add"), "PATIENT", "{}").andExpect(status().isForbidden());
        appel(post("/api/pharmacies/add"), "PHARMACIEN", "{}").andExpect(status().isForbidden());
        appel(post("/api/stocks/add"), "MEDECIN", "{}").andExpect(status().isForbidden());
        appel(get("/api/reservations/all"), "PATIENT", null).andExpect(status().isForbidden());
        appel(get("/api/medications/all"), "PATIENT", null).andExpect(status().isOk());
        appel(post("/api/medications/add"), "PHARMACIEN", "{\"nom\":\"X\"}").andExpect(status().isOk());
    }

    @Test
    void lesFichesLuesParMs4EtMs5RestentAccessiblesSansToken() throws Exception {
        mvc.perform(get("/api/medications/get/" + medicament.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Doliprane"));
        mvc.perform(get("/api/pharmacies/get/" + pharmacie.getId())).andExpect(status().isOk());
    }

    @Test
    void unPatientNeGereQueSesReservations() throws Exception {
        Stock s = stock(50, 5);
        long mienne = reserver(s, "P001", 1), autre = reserver(s, "P002", 1);
        appel(get("/api/reservations/patient/P001"), "PATIENT", null).andExpect(jsonPath("$.length()").value(1));
        appel(get("/api/reservations/patient/P002"), "PATIENT", null).andExpect(status().isForbidden());
        appel(get("/api/reservations/get/" + autre), "PATIENT", null).andExpect(status().isForbidden());
        appel(post("/api/reservations/add/" + s.getId()), "PATIENT", "{\"patientId\":\"P002\",\"quantite\":1}")
                .andExpect(status().isForbidden());
        appel(put("/api/reservations/changer-statut/" + autre + "/ANNULEE"), "PATIENT", null).andExpect(status().isForbidden());
        appel(put("/api/reservations/changer-statut/" + mienne + "/CONFIRMEE"), "PATIENT", null).andExpect(status().isForbidden());
        appel(put("/api/reservations/changer-statut/" + mienne + "/ANNULEE"), "PATIENT", null).andExpect(status().isOk());
        assertThat(stocks.findById(s.getId()).orElseThrow().getQuantite()).isEqualTo(49);
    }

    @Test
    void unPatientNePeutNiEcraserUneReservationNiAnnulerUneReservationRetiree() throws Exception {
        Stock s = stock(50, 5);
        long autre = reserver(s, "P002", 1);
        appel(post("/api/reservations/add/" + s.getId()), "PATIENT",
                "{\"id\":" + autre + ",\"patientId\":\"P001\",\"quantite\":1}").andExpect(status().isOk());
        assertThat(reservations.findById(autre).orElseThrow().getPatientId()).isEqualTo("P002");
        long mienne = reservations.findByPatientId("P001").get(0).getId();
        statut(mienne, "CONFIRMEE");
        statut(mienne, "RETIREE");
        appel(put("/api/reservations/changer-statut/" + mienne + "/ANNULEE"), "PATIENT", null).andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- Doublons et stock

    private ResultActions demander(Stock s, int quantite) throws Exception {
        return appel(post("/api/reservations/add/" + s.getId()), "PATIENT",
                "{\"patientId\":\"P001\",\"quantite\":" + quantite + "}");
    }

    private void statut(long reservation, String statut) throws Exception {
        appel(put("/api/reservations/changer-statut/" + reservation + "/" + statut), "PHARMACIEN", null).andExpect(status().isOk());
    }

    private int quantite(Stock s) {
        return stocks.findById(s.getId()).orElseThrow().getQuantite();
    }

    @Test
    void unPatientNePeutPasRefaireLaMemeReservationTantQuElleEstEnCours() throws Exception {
        Stock s = stock(50, 5);
        long id = reserver(s, "P001", 1);
        demander(s, 1).andExpect(status().isConflict()).andExpect(jsonPath("$.message").isNotEmpty());
        statut(id, "CONFIRMEE");
        demander(s, 1).andExpect(status().isConflict());
        assertThat(quantite(s)).isEqualTo(49); // les refus ne touchent pas au stock

        reserver(s, "P002", 1); // un autre patient peut reserver
        statut(id, "RETIREE");
        demander(s, 1).andExpect(status().isOk()); // terminee : nouvelle reservation possible
    }

    @Test
    void leStockDiminueUneSeuleFoisEtRevientSiAnnulation() throws Exception {
        Stock s = stock(50, 5);
        long servie = reserver(s, "P001", 2), annulee = reserver(s, "P002", 3);
        assertThat(quantite(s)).isEqualTo(45);
        statut(servie, "CONFIRMEE");
        statut(servie, "RETIREE");
        assertThat(quantite(s)).isEqualTo(45);
        statut(annulee, "ANNULEE");
        assertThat(quantite(s)).isEqualTo(48);
    }

    @Test
    void uneQuantiteInferieureA1EstRefusee() throws Exception {
        Stock s = stock(50, 5);
        demander(s, -5).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
        demander(s, 0).andExpect(status().isBadRequest());
        assertThat(quantite(s)).isEqualTo(50);
        assertThat(reservations.count()).isZero();
    }

    @Test
    void leStatutSuitLeCycleEtUneReservationTermineeNeChangePlus() throws Exception {
        Stock s = stock(50, 5);
        long id = reserver(s, "P001", 1);
        refuse(id, "RETIREE"); // pas encore confirmee
        statut(id, "ANNULEE");
        for (String statut : new String[]{"EN_ATTENTE", "CONFIRMEE", "RETIREE", "ANNULEE"}) refuse(id, statut);
        assertThat(quantite(s)).isEqualTo(50); // rendu une seule fois
    }

    private void refuse(long reservation, String statut) throws Exception {
        appel(put("/api/reservations/changer-statut/" + reservation + "/" + statut), "PHARMACIEN", null).andExpect(status().isConflict());
    }

    @Test
    void modifierLaQuantiteDUneReservationMetLeStockAJour() throws Exception {
        Stock s = stock(50, 5);
        long id = reserver(s, "P001", 2);
        modifier(id, 6, "EN_ATTENTE").andExpect(status().isOk()).andExpect(jsonPath("$.stock.quantite").value(44));
        modifier(id, -5, "EN_ATTENTE").andExpect(status().isBadRequest());
        modifier(id, 100, "EN_ATTENTE").andExpect(status().isConflict());
        modifier(id, 6, "RETIREE").andExpect(status().isConflict());
        modifier(999999, 1, "EN_ATTENTE").andExpect(status().isNotFound());
        assertThat(quantite(s)).isEqualTo(44);
    }

    private ResultActions modifier(long id, int quantite, String statut) throws Exception {
        return appel(put("/api/reservations/update"), "PHARMACIEN", "{\"id\":" + id
                + ",\"patientId\":\"P001\",\"quantite\":" + quantite + ",\"statut\":\"" + statut + "\"}");
    }

    // ---------------------------------------------------------------- RabbitMQ : producteur

    @Test
    void uneReservationPublieReservationCreee() throws Exception {
        reserver(stock(50, 5), "P001", 2);
        assertThat(evenement("reservationCreee.ms7").get("quantite").asInt()).isEqualTo(2);
        verifyNoMoreInteractions(rabbitTemplate); // stock suffisant : pas de StockFaible
    }

    @Test
    void stockFaibleEstPublieUneSeuleFoisAuPassageSousLeSeuil() throws Exception {
        Stock s = stock(12, 10);
        reserver(s, "P001", 2);
        reserver(s, "P002", 1); // deja faible : pas de nouvelle alerte
        JsonNode ms5 = evenement("stockFaible.ms5");
        assertThat(ms5).isEqualTo(evenement("stockFaible.ms7"));
        assertThat(ms5.get("quantite").asInt()).isEqualTo(10);
        assertThat(ms5.get("seuilAlerte").asInt()).isEqualTo(10);
    }

    @Test
    void laMiseAJourDUnStockPublieStockFaible() throws Exception {
        Stock s = stock(50, 10);
        appel(put("/api/stocks/update"), "PHARMACIEN", "{\"id\":" + s.getId() + ",\"quantite\":3,\"seuilAlerte\":10,"
                + "\"pharmacie\":{\"id\":" + pharmacie.getId() + "},\"medicament\":{\"id\":" + medicament.getId() + "}}")
                .andExpect(status().isOk());
        assertThat(evenement("stockFaible.ms5").get("quantite").asInt()).isEqualTo(3);
    }

    @Test
    void uneReservationRefuseeNePublieRien() throws Exception {
        demander(stock(1, 0), 5).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Stock insuffisant")));
        verifyNoInteractions(rabbitTemplate);
        assertThat(reservations.count()).isZero();
    }

    @Test
    void rabbitMqArreteNeBloquePasLaReservation() throws Exception {
        doThrow(new AmqpConnectException(new RuntimeException("arrete")))
                .when(rabbitTemplate).convertAndSend(anyString(), any(Object.class));
        reserver(stock(50, 5), "P001", 1);
        assertThat(reservations.count()).isEqualTo(1);
    }

    // ---------------------------------------------------------------- RabbitMQ : consommateur

    @Test
    void unePrescriptionPublieStockFaibleSiLeStockTotalEstBas() throws Exception {
        stock(4, 10);
        consumer.recevoirPrescriptionCreee("{\"eventId\":\"e1\",\"medicamentId\":" + medicament.getId() + "}");
        assertThat(evenement("stockFaible.ms5").get("quantite").asInt()).isEqualTo(4);
        evenement("stockFaible.ms7");
    }

    @Test
    void unePrescriptionNePublieRienSiLeTotalSuffitOuSiLeMessageEstInvalide() {
        stock(4, 10);
        Pharmacie autre = pharmacies.save(new Pharmacie(null, "Autre", "Rue 2", "Tunis", "72", List.of()));
        stocks.save(new Stock(null, 40, 10, null, autre, medicament, List.of()));
        consumer.recevoirPrescriptionCreee("{\"medicamentId\":" + medicament.getId() + "}");
        consumer.recevoirPrescriptionCreee("pas du json");
        consumer.recevoirPrescriptionCreee("{}");
        verifyNoInteractions(rabbitTemplate);
    }

    // ---------------------------------------------------------------- OpenFeign vers MS7

    @Test
    void laDisponibiliteContientLaPrevisionDeMs7() throws Exception {
        stock(20, 5);
        when(previsionClient.getPrevisions(medicament.getId())).thenReturn(List.of(
                new PrevisionDTO(-1L, medicament.getId(), 99.0, "FAIBLE"),
                new PrevisionDTO(pharmacie.getId(), medicament.getId(), 14.5, "ELEVE")));
        appel(get("/api/medications/" + medicament.getId() + "/availability"), "PATIENT", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.medicament.nom").value("Doliprane"))
                .andExpect(jsonPath("$.pharmacies[0].quantite").value(20))
                .andExpect(jsonPath("$.pharmacies[0].demandePrevue").value(14.5))
                .andExpect(jsonPath("$.pharmacies[0].risqueRupture").value("ELEVE"));
    }

    @Test
    void ms7ArreteLaFicheEstAfficheeSansPrevision() throws Exception {
        stock(20, 5);
        when(previsionClient.getPrevisions(any())).thenThrow(new RuntimeException("MS7 arrete"));
        appel(get("/api/medications/" + medicament.getId() + "/availability"), "PATIENT", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.pharmacies[0].pharmacie.nom").value("Centrale"))
                .andExpect(jsonPath("$.pharmacies[0].risqueRupture").isEmpty());
        appel(get("/api/medications/999999/availability"), "PATIENT", null).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- Erreurs Problem Details

    private void probleme(ResultActions reponse, int statut, String titre, String url) throws Exception {
        reponse.andExpect(status().is(statut))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value(titre))
                .andExpect(jsonPath("$.status").value(statut))
                .andExpect(jsonPath("$.instance").value(url))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        JsonNode json = mapper.readTree(reponse.andReturn().getResponse().getContentAsByteArray());
        assertThat(json.get("detail").asText()).isNotBlank();
        assertThat(json.get("message")).isEqualTo(json.get("detail")); // champ lu par le front
    }

    @Test
    void lesErreursSontAuFormatProblemDetails() throws Exception {
        Stock s = stock(3, 1);
        String reserver = "/api/reservations/add/" + s.getId();
        probleme(demander(s, 0), 400, "Données invalides", reserver);
        probleme(demander(s, 9), 409, "Règle métier non respectée", reserver);
        probleme(appel(post(reserver), "PATIENT", "pas du json"), 400, "Requête illisible", reserver);
        probleme(appel(get("/api/medications/get/abc"), "PATIENT", null), 400, "Paramètre invalide", "/api/medications/get/abc");
        probleme(mvc.perform(get("/api/stocks/all")), 401, "Non authentifié", "/api/stocks/all");
        probleme(mvc.perform(get("/api/stocks/all").header("Authorization", "Bearer faux")), 401, "Non authentifié", "/api/stocks/all");
        probleme(appel(get("/api/stocks/all"), "PATIENT", null), 403, "Accès refusé", "/api/stocks/all");
        probleme(appel(get("/api/reservations/patient/P002"), "PATIENT", null), 403, "Accès refusé", "/api/reservations/patient/P002");
    }

    @Test
    void uneRessourceInconnueRenvoie404() throws Exception {
        for (String url : new String[]{"/api/medications/get/999999", "/api/pharmacies/get/999999",
                "/api/stocks/get/999999", "/api/reservations/get/999999", "/api/medications/999999/availability"}) {
            probleme(appel(get(url), "ADMIN", null), 404, "Ressource introuvable", url);
        }
        appel(post("/api/reservations/add/999999"), "PATIENT", "{\"patientId\":\"P001\",\"quantite\":1}").andExpect(status().isNotFound());
        appel(put("/api/reservations/changer-statut/999999/ANNULEE"), "ADMIN", null).andExpect(status().isNotFound());
        String affecter = "{\"quantite\":5,\"seuilAlerte\":1}";
        appel(post("/api/stocks/affecter/999999/" + medicament.getId()), "ADMIN", affecter).andExpect(status().isNotFound());
        appel(post("/api/stocks/affecter/" + pharmacie.getId() + "/999999"), "ADMIN", affecter).andExpect(status().isNotFound());
        assertThat(stocks.count()).isZero();
    }
}
