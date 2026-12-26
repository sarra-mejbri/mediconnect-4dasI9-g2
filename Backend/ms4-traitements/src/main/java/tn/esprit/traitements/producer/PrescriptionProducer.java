package tn.esprit.traitements.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.traitements.config.RabbitMQConfig;
import tn.esprit.traitements.entity.Prescription;

import java.time.LocalDateTime;
import java.util.UUID;

/** Communication asynchrone : MS4 publie PrescriptionCreee (consommateur : MS1, qui verifie le stock). */
@Service
public class PrescriptionProducer {

    private final RabbitTemplate rabbitTemplate;

    public PrescriptionProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerPrescriptionCreee(Prescription p) {
        String message = "{"
                + "\"eventId\":\"" + UUID.randomUUID() + "\","
                + "\"date\":\"" + LocalDateTime.now().withNano(0) + "\","
                + "\"prescriptionId\":" + p.getId() + ","
                + "\"traitementId\":" + p.getTraitement().getId() + ","
                + "\"patientId\":\"" + p.getTraitement().getPatientId() + "\","
                + "\"medicamentId\":" + p.getMedicamentId() + ","
                + "\"frequenceParJour\":" + p.getFrequenceParJour()
                + "}";
        try {
            // Exchange par defaut : la routing key = nom de la queue (declaree par MS1)
            rabbitTemplate.convertAndSend(RabbitMQConfig.PRESCRIPTION_CREEE_MS1, message);
            System.out.println("Evenement envoye a RabbitMQ (" + RabbitMQConfig.PRESCRIPTION_CREEE_MS1 + ") : " + message);
        } catch (Exception e) {
            System.out.println("RabbitMQ indisponible, evenement non envoye : " + message);
        }
    }
}
