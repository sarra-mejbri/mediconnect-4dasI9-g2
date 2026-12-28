package tn.esprit.gardes;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.esprit.gardes.entity.Zone;
import tn.esprit.gardes.integration.CommunicationGardes;
import tn.esprit.gardes.integration.Partenaires;
import tn.esprit.gardes.repository.ZoneRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Map;
import feign.FeignException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tn.esprit.gardes.entity.ServiceUrgence;
import tn.esprit.gardes.enums.TypeUrgence;
import tn.esprit.gardes.repository.ServiceUrgenceRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Ms5ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ZoneRepository zones;
    @Autowired CommunicationGardes communication;
    @Autowired ObjectMapper mapper;
    @MockBean RabbitTemplate rabbit;
    @MockBean Partenaires.Pharmacies pharmacies;
    @MockBean Partenaires.Chambres chambres;
    @MockBean JwtDecoder decoder;
    @Autowired ServiceUrgenceRepository urgences;

    private RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void rechercheAvecStockEnTempsReel() throws Exception {
        Zone zone = zones.save(Zone.builder().nom("Nord").ville("Tunis").latitude(36.8).longitude(10.1).build());
        String date = LocalDate.now().plusDays(2).toString();
        String body = """
                {"pharmacieId":77,"zoneId":%d,"date":"%s","heureDebut":"08:00","heureFin":"20:00"}
                """.formatted(zone.getId(), date);
        when(pharmacies.trouver(77L)).thenReturn(new Partenaires.Pharmacie(77L, "Nord", "Rue B", "Tunis", "71123456"));
        var created = mvc.perform(post("/api/on-call/shifts").with(role("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn();
        long id = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        var search = get("/api/on-call/pharmacies").param("zone", "Nord").param("date", date).with(role("PATIENT"));
        mvc.perform(search).andExpect(status().isOk()).andExpect(jsonPath("$[0].stockFaible").value(false));
        communication.recevoir("""
                {"eventId":"%s","pharmacieId":77,"medicamentId":5,"quantite":1,"date":"%s"}
                """.formatted(UUID.randomUUID(), LocalDateTime.now().minusMinutes(1)));
        mvc.perform(get("/api/on-call/pharmacies").param("zone", " NORD ").param("date", date).with(role("PATIENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].stockFaible").value(true));
        verify(pharmacies, times(3)).trouver(77L);
        mvc.perform(put("/api/on-call/shifts/{id}", id).with(role("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body.replace("20:00", "18:00")))
                .andExpect(status().isOk());
        mvc.perform(search).andExpect(jsonPath("$[0].heureFin").value("18:00:00"));
        mvc.perform(delete("/api/on-call/shifts/{id}", id).with(role("ADMIN"))).andExpect(status().isNoContent());
        mvc.perform(search).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void seulsLesRolesDuClientGatewaySontAcceptes() throws Exception {
        Jwt token = Jwt.withTokenValue("test").header("alg", "RS256")
                .claim("realm_access", Map.of("roles", java.util.List.of("ADMIN")))
                .claim("resource_access", Map.of("mediconnect-gateway", Map.of("roles", java.util.List.of("PATIENT"))))
                .build();
        when(decoder.decode("test")).thenReturn(token);
        mvc.perform(get("/api/zones").header("Authorization", "Bearer test")).andExpect(status().isOk());
        mvc.perform(post("/api/zones").header("Authorization", "Bearer test"))
                .andExpect(status().isForbidden());
    }

    @Test
    void urgenceSansMs6ResteConsultable() throws Exception {
        Zone zone = zones.save(Zone.builder().nom("Lac").ville("Tunis").latitude(36.8).longitude(10.1).build());
        urgences.save(ServiceUrgence.builder().nom("Clinique").type(TypeUrgence.CLINIQUE)
                .adresse("Rue A").latitude(36.8).longitude(10.1).telephone("71123456").zone(zone).build());
        when(chambres.disponibles()).thenThrow(FeignException.class);
        mvc.perform(get("/api/on-call/emergency-services").param("lat", "36.8").param("lng", "10.1")
                .with(role("PATIENT"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Clinique"))
                .andExpect(jsonPath("$[0].chambresDisponibles").doesNotExist());
    }

    @Test
    void securiteEtErreurs() throws Exception {
        mvc.perform(get("/api/zones")).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post("/api/on-call/shifts").with(role("PATIENT"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post("/api/on-call/shifts").with(role("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.pharmacieId").exists());
        mvc.perform(get("/api/on-call/shifts/99999").with(role("PATIENT")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void creationEtPublicationApresCommit() throws Exception {
        Zone zone = zones.save(Zone.builder().nom("Centre").ville("Tunis").latitude(36.8).longitude(10.1).build());
        String body = """
                {"pharmacieId":41,"zoneId":%d,"date":"%s","heureDebut":"08:00","heureFin":"20:00"}
                """.formatted(zone.getId(), LocalDate.now().plusDays(1));
        when(pharmacies.trouver(41L)).thenReturn(new Partenaires.Pharmacie(41L, "Atlas", "Rue A", "Tunis", "71123456"));
        mvc.perform(post("/api/on-call/shifts").with(role("PHARMACIEN"))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.nomPharmacie").value("Atlas"));
        mvc.perform(post("/api/on-call/shifts").with(role("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(rabbit).convertAndSend(org.mockito.ArgumentMatchers.eq("gardePlanifiee.ms7"), message.capture());
        var event = mapper.readTree(message.getValue());
        assertThat(event.path("pharmacieId").asLong()).isEqualTo(41);
        assertThat(event.path("dateGarde").asText()).isEqualTo(LocalDate.now().plusDays(1).toString());
        assertThat(UUID.fromString(event.path("eventId").asText())).isNotNull();
        when(pharmacies.trouver(41L)).thenThrow(FeignException.class)
                .thenReturn(new Partenaires.Pharmacie(41L, "Atlas", "Rue A", "Tunis", "71123456"));
        mvc.perform(get("/api/on-call/pharmacies").param("zone", "Centre")
                .param("date", LocalDate.now().plusDays(1).toString()).with(role("PATIENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].stockFaible").value(false))
                .andExpect(jsonPath("$[0].nomPharmacie").value("indisponible"));
        mvc.perform(get("/api/on-call/pharmacies").param("zone", "Centre")
                .param("date", LocalDate.now().plusDays(1).toString()).with(role("PATIENT")))
                .andExpect(jsonPath("$[0].nomPharmacie").value("Atlas"));
    }

    @Test
    void alerteStockPendant24Heures() {
        String message = """
                {"eventId":"%s","pharmacieId":%d,"medicamentId":2,"quantite":3,"date":"%s"}
                """;
        String recente = message.formatted(UUID.randomUUID(), 93, LocalDateTime.now().minusHours(23));
        communication.recevoir(recente);
        communication.recevoir(recente);
        communication.recevoir(message.formatted(UUID.randomUUID(), 94, LocalDateTime.now().minusHours(25)));
        communication.recevoir("invalide");
        assertThat(communication.stockFaible(93L)).isTrue();
        assertThat(communication.stockFaible(94L)).isFalse();
    }
}
