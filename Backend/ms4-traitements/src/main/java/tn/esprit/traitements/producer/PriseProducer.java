package tn.esprit.traitements.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.traitements.config.RabbitMQConfig;
import tn.esprit.traitements.entity.Prise;

import java.time.LocalDateTime;
import java.util.UUID;

/** Communication asynchrone : MS4 publie PriseConfirmee / PriseOubliee (producer). */
@Service
public class PriseProducer {

    private final RabbitTemplate rabbitTemplate;

    public PriseProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerPriseConfirmee(Prise prise) {
        envoyer(RabbitMQConfig.PRISE_CONFIRMEE_MS7, prise);
    }

    public void envoyerPriseOubliee(Prise prise) {
        envoyer(RabbitMQConfig.PRISE_OUBLIEE_MS7, prise);
    }

    private void envoyer(String queue, Prise prise) {
        // Message = String contenant un petit JSON (format fixe dans Communication.md)
        String message = "{"
                + "\"eventId\":\"" + UUID.randomUUID() + "\","
                + "\"date\":\"" + LocalDateTime.now().withNano(0) + "\","
                + "\"priseId\":" + prise.getId() + ","
                + "\"patientId\":\"" + prise.getPrescription().getTraitement().getPatientId() + "\","
                + "\"medicamentId\":" + prise.getPrescription().getMedicamentId() + ","
                + "\"datePrevue\":\"" + prise.getDatePrevue() + "\""
                + "}";
        try {
            // Exchange par defaut : la routing key = nom de la queue
            rabbitTemplate.convertAndSend(queue, message);
            System.out.println("Evenement envoye a RabbitMQ (" + queue + ") : " + message);
        } catch (Exception e) {
            // RabbitMQ arrete : la prise est deja enregistree, on ne bloque pas l'utilisateur
            System.out.println("RabbitMQ indisponible, evenement non envoye : " + message);
        }
    }
}
