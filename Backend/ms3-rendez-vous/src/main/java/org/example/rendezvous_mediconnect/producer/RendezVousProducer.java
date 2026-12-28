package org.example.rendezvous_mediconnect.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.rendezvous_mediconnect.config.RabbitMQConfig;
import org.example.rendezvous_mediconnect.domain.RendezVous;
import org.example.rendezvous_mediconnect.security.UtilisateurConnecte;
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

    /** Contrat MS4/MS7 : eventId, date, rdvId, patientId, medecinId, debut. */
    public void publierReservation(RendezVous rdv) {
        Map<String, Object> payload = base(rdv);
        payload.put("medecinId", UtilisateurConnecte.toMedecinCode(rdv.getCreneau().getMedecin().getUserId()));
        payload.put("debut", rdv.getCreneau().getDebut().toString());
        envoyer(RabbitMQConfig.QUEUE_RDV_RESERVE_MS4, payload);
        envoyer(RabbitMQConfig.QUEUE_RDV_RESERVE_MS7, payload);
    }

    /** Contrat MS4/MS7 : eventId, date, rdvId, patientId. */
    public void publierAnnulation(RendezVous rdv) {
        Map<String, Object> payload = base(rdv);
        envoyer(RabbitMQConfig.QUEUE_RDV_ANNULE_MS4, payload);
        envoyer(RabbitMQConfig.QUEUE_RDV_ANNULE_MS7, payload);
    }

    private Map<String, Object> base(RendezVous rdv) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventId", UUID.randomUUID().toString());
        payload.put("date", Instant.now().toString());
        payload.put("rdvId", rdv.getId());
        payload.put("patientId", rdv.getPatientId());
        return payload;
    }

    private void envoyer(String queue, Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            rabbitTemplate.convertAndSend(queue, json);
            log.info("Message publie sur {} : {}", queue, json);
        } catch (Exception e) {
            log.warn("Envoi RabbitMQ ignore ({}) : {}", queue, e.getMessage());
        }
    }
}
