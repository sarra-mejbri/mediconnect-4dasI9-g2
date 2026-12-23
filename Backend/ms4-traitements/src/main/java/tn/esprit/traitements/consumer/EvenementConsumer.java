package tn.esprit.traitements.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.traitements.config.RabbitMQConfig;
import tn.esprit.traitements.entity.Rappel;
import tn.esprit.traitements.enums.TypeRappel;
import tn.esprit.traitements.service.RappelService;

import java.time.LocalDateTime;

/**
 * Communication asynchrone : MS4 ecoute les evenements de MS2 et MS3 (consumer)
 * et cree un Rappel pour le patient. Format des messages : Documentation/Communication.md
 */
@Component
public class EvenementConsumer {

    private final RappelService rappelService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public EvenementConsumer(RappelService rappelService) {
        this.rappelService = rappelService;
    }

    /** MS2 : {"eventId":"...","date":"...","demandeId":2,"patientId":"P001","interpretation":"NORMAL"} */
    @RabbitListener(queues = RabbitMQConfig.RESULTAT_DISPONIBLE_MS4)
    public void recevoirResultatDisponible(String message) {
        System.out.println("Message recu de RabbitMQ (resultatDisponible.ms4) : " + message);
        try {
            JsonNode json = objectMapper.readTree(message);
            creerRappel(json.path("patientId").asText(), TypeRappel.RESULTAT,
                    "Votre resultat d'analyse (demande n " + json.path("demandeId").asText()
                            + ") est disponible : " + json.path("interpretation").asText());
        } catch (Exception e) {
            System.out.println("Message ignore (format invalide) : " + e.getMessage());
        }
    }

    /** MS3 : {"eventId":"...","date":"...","rdvId":5,"patientId":"P001","medecinId":"M001","debut":"2026-12-22T09:00:00"} */
    @RabbitListener(queues = RabbitMQConfig.RENDEZ_VOUS_RESERVE_MS4)
    public void recevoirRendezVousReserve(String message) {
        System.out.println("Message recu de RabbitMQ (rendezVousReserve.ms4) : " + message);
        try {
            JsonNode json = objectMapper.readTree(message);
            creerRappel(json.path("patientId").asText(), TypeRappel.RENDEZ_VOUS,
                    "Rendez-vous n " + json.path("rdvId").asText() + " confirme le "
                            + json.path("debut").asText() + ". Pensez a apporter votre traitement en cours.");
        } catch (Exception e) {
            System.out.println("Message ignore (format invalide) : " + e.getMessage());
        }
    }

    /** MS3 : {"eventId":"...","date":"...","rdvId":5,"patientId":"P001"} */
    @RabbitListener(queues = RabbitMQConfig.RENDEZ_VOUS_ANNULE_MS4)
    public void recevoirRendezVousAnnule(String message) {
        System.out.println("Message recu de RabbitMQ (rendezVousAnnule.ms4) : " + message);
        try {
            JsonNode json = objectMapper.readTree(message);
            creerRappel(json.path("patientId").asText(), TypeRappel.RENDEZ_VOUS,
                    "Votre rendez-vous n " + json.path("rdvId").asText()
                            + " a ete annule. Continuez votre traitement en cours.");
        } catch (Exception e) {
            System.out.println("Message ignore (format invalide) : " + e.getMessage());
        }
    }

    private void creerRappel(String patientId, TypeRappel type, String texte) {
        Rappel rappel = new Rappel();
        rappel.setPatientId(patientId);
        rappel.setType(type);
        rappel.setDateEnvoi(LocalDateTime.now().withNano(0));
        rappel.setMessage(texte);
        rappel.setEnvoye(false);
        Rappel saved = rappelService.create(rappel, null); // pas de prise liee
        System.out.println("Rappel cree (id " + saved.getId() + ") pour le patient " + patientId);
    }
}
