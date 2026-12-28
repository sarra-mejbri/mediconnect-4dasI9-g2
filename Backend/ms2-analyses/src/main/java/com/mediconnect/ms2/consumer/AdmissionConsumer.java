package com.mediconnect.ms2.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediconnect.ms2.config.RabbitMQConfig;
import com.mediconnect.ms2.service.BilanEntreeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Communication asynchrone : MS2 ecoute AdmissionCreee (MS6).
 * Admission en URGENCE -> bilan d'entree (demande d'analyse URGENTE) ; sinon le message est ignore.
 */
@Component
public class AdmissionConsumer {

    private static final Logger log = LoggerFactory.getLogger(AdmissionConsumer.class);

    private final BilanEntreeService bilanEntreeService;
    private final ObjectMapper objectMapper;

    public AdmissionConsumer(BilanEntreeService bilanEntreeService, ObjectMapper objectMapper) {
        this.bilanEntreeService = bilanEntreeService;
        this.objectMapper = objectMapper;
    }

    /** MS6 : {"eventId":"...","date":"...","admissionId":4,"patientId":"P001","type":"URGENCE"} */
    @RabbitListener(queues = RabbitMQConfig.ADMISSION_CREEE_MS2)
    public void recevoirAdmissionCreee(String message) {
        log.info("Message recu de RabbitMQ (admissionCreee.ms2) : {}", message);
        try {
            JsonNode json = objectMapper.readTree(message);
            if (!"URGENCE".equals(json.path("type").asText())) return;

            String patientId = json.path("patientId").asText("");
            if (patientId.isBlank()) throw new IllegalArgumentException("patientId manquant");
            String eventId = json.hasNonNull("eventId") ? json.get("eventId").asText() : null;
            LocalDateTime date = json.hasNonNull("date")
                    ? LocalDateTime.parse(json.get("date").asText())
                    : LocalDateTime.now().withNano(0);

            bilanEntreeService.creer(eventId, patientId, date);
        } catch (Exception e) {
            // Le consommateur ne doit jamais planter (Communication.md)
            log.warn("Message ignore : {}", e.getMessage());
        }
    }
}
