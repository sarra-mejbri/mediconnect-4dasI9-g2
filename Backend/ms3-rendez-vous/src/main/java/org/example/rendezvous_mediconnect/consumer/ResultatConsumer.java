package org.example.rendezvous_mediconnect.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.rendezvous_mediconnect.config.RabbitMQConfig;
import org.example.rendezvous_mediconnect.domain.DemandeRendezVous;
import org.example.rendezvous_mediconnect.repository.DemandeRendezVousRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MS2 : {"eventId","date","demandeId","patientId","interpretation":"CRITIQUE"}
 * Un resultat critique cree une demande de rendez-vous prioritaire.
 */
@Component
public class ResultatConsumer {

    private static final Logger log = LoggerFactory.getLogger(ResultatConsumer.class);
    private final DemandeRendezVousRepository repository;
    private final ObjectMapper objectMapper;

    public ResultatConsumer(DemandeRendezVousRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_RESULTAT_DISPONIBLE_MS3)
    public void recevoirResultatDisponible(String message) {
        try {
            JsonNode json = objectMapper.readTree(message);
            if (!"CRITIQUE".equals(json.path("interpretation").asText())) return;

            String patientId = json.path("patientId").asText("");
            if (patientId.isBlank()) throw new IllegalArgumentException("patientId manquant");

            String eventId = json.hasNonNull("eventId") ? json.get("eventId").asText() : null;
            if (eventId != null && repository.existsByEventId(eventId)) return;

            Long demandeId = json.hasNonNull("demandeId") ? json.get("demandeId").asLong() : null;
            LocalDateTime date = date(json);
            String motif = demandeId == null
                    ? "Résultat critique : prise de rendez-vous prioritaire"
                    : "Résultat critique, demande d'analyse " + demandeId;

            DemandeRendezVous saved = repository.save(
                    new DemandeRendezVous(patientId, demandeId, motif, date, eventId));
            log.info("Demande prioritaire {} pour le patient {}", saved.getId(), patientId);
        } catch (Exception e) {
            log.warn("Message resultatDisponible.ms3 ignore : {}", e.getMessage());
        }
    }

    private LocalDateTime date(JsonNode json) {
        if (!json.hasNonNull("date")) return LocalDateTime.now();
        String valeur = json.get("date").asText();
        try {
            return LocalDateTime.parse(valeur);
        } catch (Exception ignored) {
            try {
                return java.time.OffsetDateTime.parse(valeur).toLocalDateTime();
            } catch (Exception ignoredToo) {
                return LocalDateTime.now();
            }
        }
    }
}
