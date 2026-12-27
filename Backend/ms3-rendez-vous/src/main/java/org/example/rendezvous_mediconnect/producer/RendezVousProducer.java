package org.example.rendezvous_mediconnect.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.rendezvous_mediconnect.config.RabbitMQConfig;
import org.example.rendezvous_mediconnect.domain.RendezVous;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class RendezVousProducer {
    private static final Logger log = LoggerFactory.getLogger(RendezVousProducer.class);
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public RendezVousProducer(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public void publierReservation(RendezVous rdv) {
        String json = buildPayload(rdv, "RESERVE");
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_RDV_RESERVE_MS4, json);
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_RDV_RESERVE_MS7, json);
        log.info("Notification RDV RESERVE publiee vers MS4 et MS7 : {}", json);
    }

    public void publierAnnulation(RendezVous rdv) {
        String json = buildPayload(rdv, "ANNULE");
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_RDV_ANNULE_MS4, json);
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_RDV_ANNULE_MS7, json);
        log.info("Notification RDV ANNULE publiee vers MS4 et MS7 : {}", json);
    }

    private String buildPayload(RendezVous rdv, String action) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("eventId", UUID.randomUUID().toString());
            payload.put("date", Instant.now().toString());
            payload.put("rendezVousId", rdv.getId());
            payload.put("patientId", rdv.getPatientId());
            payload.put("medecinId", rdv.getCreneau().getMedecin().getId());
            payload.put("dateHeure", rdv.getCreneau().getDebut().toString());
            payload.put("statut", action);
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new RuntimeException("Erreur serialisation JSON RabbitMQ", e);
        }
    }
}
