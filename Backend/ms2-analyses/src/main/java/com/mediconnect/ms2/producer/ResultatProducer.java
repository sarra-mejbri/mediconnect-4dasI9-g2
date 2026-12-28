package com.mediconnect.ms2.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediconnect.ms2.config.RabbitMQConfig;
import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.entity.Resultat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Communication asynchrone : MS2 publie ResultatDisponible vers MS3, MS4, MS6 et MS7 (producer). */
@Service
public class ResultatProducer {

    private static final Logger log = LoggerFactory.getLogger(ResultatProducer.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public ResultatProducer(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public void envoyerResultatDisponible(Resultat resultat) {
        DemandeAnalyse demande = resultat.getAnalyse().getDemande();

        // Message = String contenant un petit JSON (format fixe dans Communication.md)
        Map<String, Object> evenement = new LinkedHashMap<>();
        evenement.put("eventId", UUID.randomUUID().toString());
        evenement.put("date", LocalDateTime.now().withNano(0).toString());
        evenement.put("demandeId", demande.getId());
        evenement.put("patientId", demande.getPatientId());
        evenement.put("interpretation", resultat.getInterpretation().name());

        // Un seul evenement (meme eventId), envoye dans la queue de chaque consommateur
        for (String queue : RabbitMQConfig.QUEUES_RESULTAT_DISPONIBLE) {
            try {
                String message = objectMapper.writeValueAsString(evenement);
                rabbitTemplate.convertAndSend(queue, message);
                log.info("Evenement envoye a RabbitMQ ({}) : {}", queue, message);
            } catch (Exception e) {
                // RabbitMQ arrete : le resultat est deja enregistre, on ne bloque pas le laborantin
                log.warn("RabbitMQ indisponible, evenement non envoye ({}) : {}", queue, evenement);
            }
        }
    }
}
