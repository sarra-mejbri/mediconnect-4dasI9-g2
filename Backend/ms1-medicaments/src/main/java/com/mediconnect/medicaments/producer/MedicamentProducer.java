package com.mediconnect.medicaments.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediconnect.medicaments.config.RabbitMQConfig;
import com.mediconnect.medicaments.entity.Reservation;
import com.mediconnect.medicaments.entity.Stock;
import lombok.AllArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Communication asynchrone : MS1 publie ReservationCreee et StockFaible (producer). */
@Service
@AllArgsConstructor
public class MedicamentProducer {

    RabbitTemplate rabbitTemplate;
    ObjectMapper objectMapper;

    public void envoyerReservationCreee(Reservation reservation) {
        if (incomplet(reservation.getStock())) return;
        Map<String, Object> evenement = nouvelEvenement(reservation.getStock());
        evenement.put("quantite", reservation.getQuantite());
        publier(evenement, RabbitMQConfig.RESERVATION_CREEE_MS7);
    }

    public void envoyerStockFaible(Stock stock) {
        if (incomplet(stock)) return;
        Map<String, Object> evenement = nouvelEvenement(stock);
        evenement.put("quantite", stock.getQuantite());
        evenement.put("seuilAlerte", stock.getSeuilAlerte());
        // Un seul evenement (meme eventId), envoye dans la queue de chaque consommateur
        publier(evenement, RabbitMQConfig.STOCK_FAIBLE_MS5, RabbitMQConfig.STOCK_FAIBLE_MS7);
    }

    /** Stock pas encore affecte a une pharmacie et a un medicament : rien a annoncer */
    private boolean incomplet(Stock stock) {
        return stock.getPharmacie() == null || stock.getMedicament() == null;
    }

    private Map<String, Object> nouvelEvenement(Stock stock) {
        // Message = String contenant un petit JSON (format fixe dans Communication.md)
        Map<String, Object> evenement = new LinkedHashMap<>();
        evenement.put("eventId", UUID.randomUUID().toString());
        evenement.put("date", LocalDateTime.now().withNano(0).toString());
        evenement.put("medicamentId", stock.getMedicament().getId());
        evenement.put("pharmacieId", stock.getPharmacie().getId());
        return evenement;
    }

    /** Dans une transaction, l'evenement part apres le commit : jamais d'annonce pour une reservation annulee */
    private void publier(Map<String, Object> evenement, String... queues) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            envoyer(evenement, queues);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                envoyer(evenement, queues);
            }
        });
    }

    private void envoyer(Map<String, Object> evenement, String... queues) {
        for (String queue : queues) {
            try {
                String message = objectMapper.writeValueAsString(evenement);
                rabbitTemplate.convertAndSend(queue, message);
                System.out.println("Evenement envoye a RabbitMQ (" + queue + ") : " + message);
            } catch (Exception e) {
                // RabbitMQ arrete : la reservation / le stock est deja enregistre, on ne bloque pas l'utilisateur
                System.out.println("RabbitMQ indisponible, evenement non envoye (" + queue + ") : " + evenement);
            }
        }
    }
}
