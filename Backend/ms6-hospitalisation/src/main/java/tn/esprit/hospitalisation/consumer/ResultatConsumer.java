package tn.esprit.hospitalisation.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.hospitalisation.config.RabbitMQConfig;
import tn.esprit.hospitalisation.entity.AlerteHospitalisation;
import tn.esprit.hospitalisation.repository.AlerteHospitalisationRepository;

import java.time.LocalDateTime;

/**
 * Communication asynchrone : MS6 ecoute ResultatDisponible (MS2).
 * Resultat CRITIQUE -> alerte pour les medecins, jamais d'admission automatique (evite une boucle avec MS2).
 */
@Component
@RequiredArgsConstructor
public class ResultatConsumer {

    private final AlerteHospitalisationRepository repository;
    private final ObjectMapper objectMapper;

    /** MS2 : {"eventId":"...","date":"...","demandeId":2,"patientId":"P001","interpretation":"CRITIQUE"} */
    @RabbitListener(queues = RabbitMQConfig.RESULTAT_DISPONIBLE_MS6)
    public void recevoirResultatDisponible(String message) {
        System.out.println("Message recu de RabbitMQ (resultatDisponible.ms6) : " + message);
        try {
            JsonNode json = objectMapper.readTree(message);
            if (!"CRITIQUE".equals(json.path("interpretation").asText())) return;

            String patientId = json.path("patientId").asText("");
            if (patientId.isBlank()) throw new IllegalArgumentException("patientId manquant");
            String eventId = json.hasNonNull("eventId") ? json.get("eventId").asText() : null;
            if (eventId != null && repository.existsByEventId(eventId)) return; // message deja traite

            AlerteHospitalisation alerte = repository.save(AlerteHospitalisation.builder()
                    .eventId(eventId)
                    .patientId(patientId)
                    .demandeId(json.hasNonNull("demandeId") ? json.get("demandeId").asLong() : null)
                    .date(json.hasNonNull("date") ? LocalDateTime.parse(json.get("date").asText()) : LocalDateTime.now())
                    .build());
            System.out.println("Alerte d'hospitalisation creee (id " + alerte.getId() + ") pour le patient " + patientId);
        } catch (Exception e) {
            // Le consommateur ne doit jamais planter (Communication.md)
            System.out.println("Message ignore : " + e.getMessage());
        }
    }
}
