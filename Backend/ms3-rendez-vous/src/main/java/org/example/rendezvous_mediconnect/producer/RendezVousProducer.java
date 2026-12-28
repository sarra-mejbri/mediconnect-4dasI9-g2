package org.example.rendezvous_mediconnect.producer;

import org.example.rendezvous_mediconnect.config.RabbitMQConfig;
import org.example.rendezvous_mediconnect.domain.RendezVous;
import org.example.rendezvous_mediconnect.security.UtilisateurConnecte;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** MS3 publie RendezVousReserve et RendezVousAnnule vers MS4 et MS7 (format : Documentation/Communication.md). */
@Service
public class RendezVousProducer {
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
    private static final Logger log = LoggerFactory.getLogger(RendezVousProducer.class);
    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public RendezVousProducer(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
    }

    /** {"eventId","date","rdvId":5,"patientId":"P001","medecinId":"M001","debut":"2026-12-28T09:00:00"} */
    public void publierReservation(RendezVous rdv) {
        Map<String, Object> evenement = evenement(rdv);
        evenement.put("medecinId", UtilisateurConnecte.codeMedecin(rdv.getCreneau().getMedecin().getUserId()));
        evenement.put("debut", rdv.getCreneau().getDebut().toString());
        envoyer(evenement, RabbitMQConfig.QUEUE_RDV_RESERVE_MS4, RabbitMQConfig.QUEUE_RDV_RESERVE_MS7);
    }

    /** {"eventId","date","rdvId":5,"patientId":"P001"} */
    public void publierAnnulation(RendezVous rdv) {
        envoyer(evenement(rdv), RabbitMQConfig.QUEUE_RDV_ANNULE_MS4, RabbitMQConfig.QUEUE_RDV_ANNULE_MS7);
    }

    private Map<String, Object> evenement(RendezVous rdv) {
        Map<String, Object> evenement = new LinkedHashMap<>();
        evenement.put("eventId", UUID.randomUUID().toString());
        evenement.put("date", LocalDateTime.now(TUNIS).withNano(0).toString());
        evenement.put("rdvId", rdv.getId());
        evenement.put("patientId", rdv.getPatientId());
        return evenement;
    }

    private void envoyer(Map<String, Object> evenement, String... queues) {
        for (String queue : queues) {
            try {
                String message = jsonMapper.writeValueAsString(evenement);
                rabbitTemplate.convertAndSend(queue, message);
                log.info("Evenement envoye a RabbitMQ ({}) : {}", queue, message);
            } catch (Exception e) {
                // RabbitMQ arrete : le rendez-vous reste enregistre, on ne bloque pas l'utilisateur
                log.warn("RabbitMQ indisponible, evenement non envoye ({}) : {}", queue, evenement);
            }
        }
    }
}
