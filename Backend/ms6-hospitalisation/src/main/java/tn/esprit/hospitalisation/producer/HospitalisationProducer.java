package tn.esprit.hospitalisation.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.hospitalisation.config.RabbitMQConfig;
import tn.esprit.hospitalisation.entity.Admission;
import tn.esprit.hospitalisation.entity.Sortie;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Communication asynchrone : MS6 publie AdmissionCreee et SortieEnregistree (producer). */
@Service
@RequiredArgsConstructor
public class HospitalisationProducer {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public void envoyerAdmissionCreee(Admission admission) {
        // Un seul evenement (meme eventId), envoye dans la queue de chaque consommateur
        envoyer(admission, admission.getType().name(),
                RabbitMQConfig.ADMISSION_CREEE_MS2, RabbitMQConfig.ADMISSION_CREEE_MS7);
    }

    public void envoyerSortieEnregistree(Sortie sortie) {
        envoyer(sortie.getAdmission(), sortie.getType().name(), RabbitMQConfig.SORTIE_ENREGISTREE_MS7);
    }

    private void envoyer(Admission admission, String type, String... queues) {
        // Message = String contenant un petit JSON (format fixe dans Communication.md)
        Map<String, Object> evenement = new LinkedHashMap<>();
        evenement.put("eventId", UUID.randomUUID().toString());
        evenement.put("date", LocalDateTime.now().withNano(0).toString());
        evenement.put("admissionId", admission.getId());
        evenement.put("patientId", admission.getPatientId());
        evenement.put("type", type);
        for (String queue : queues) {
            try {
                String message = objectMapper.writeValueAsString(evenement);
                rabbitTemplate.convertAndSend(queue, message);
                System.out.println("Evenement envoye a RabbitMQ (" + queue + ") : " + message);
            } catch (Exception e) {
                // RabbitMQ arrete : l'admission / la sortie est deja enregistree, on ne bloque pas l'utilisateur
                System.out.println("RabbitMQ indisponible, evenement non envoye (" + queue + ") : " + evenement);
            }
        }
    }
}
