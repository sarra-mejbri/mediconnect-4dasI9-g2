package org.example.rendezvous_mediconnect.consumer;

import org.example.rendezvous_mediconnect.config.RabbitMQConfig;
import org.example.rendezvous_mediconnect.domain.DemandeRendezVous;
import org.example.rendezvous_mediconnect.repository.DemandeRendezVousRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** MS3 ecoute ResultatDisponible (MS2) : resultat CRITIQUE -> demande de rendez-vous prioritaire. */
@Component
public class ResultatConsumer {
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
    private static final String MOTIF = "Résultat d'analyse critique";
    private static final Logger log = LoggerFactory.getLogger(ResultatConsumer.class);

    private final DemandeRendezVousRepository repository;
    private final JsonMapper jsonMapper;

    public ResultatConsumer(DemandeRendezVousRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    /** MS2 : {"eventId":"...","date":"...","demandeId":2,"patientId":"P001","interpretation":"CRITIQUE"} */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_RESULTAT_DISPONIBLE_MS3)
    public void recevoirResultatDisponible(String message) {
        log.info("Message recu de RabbitMQ (resultatDisponible.ms3) : {}", message);
        try {
            JsonNode json = jsonMapper.readTree(message);
            if (!"CRITIQUE".equals(json.path("interpretation").asString(""))) return;

            String patientId = json.path("patientId").asString("");
            if (patientId.isBlank()) throw new IllegalArgumentException("patientId manquant");
            String eventId = json.hasNonNull("eventId") ? json.get("eventId").asString() : null;
            if (eventId != null && repository.existsByEventId(eventId)) return; // message deja traite

            DemandeRendezVous demande = repository.save(new DemandeRendezVous(eventId, patientId,
                    json.hasNonNull("demandeId") ? json.get("demandeId").asLong() : null, MOTIF,
                    json.hasNonNull("date") ? LocalDateTime.parse(json.get("date").asString()) : LocalDateTime.now(TUNIS)));
            log.info("Demande de rendez-vous prioritaire {} creee pour le patient {}", demande.getId(), patientId);
        } catch (Exception e) {
            // Le consommateur ne doit jamais planter (Communication.md)
            log.warn("Message ignore : {}", e.getMessage());
        }
    }
}
