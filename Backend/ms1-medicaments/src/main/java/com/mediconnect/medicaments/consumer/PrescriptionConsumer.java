package com.mediconnect.medicaments.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediconnect.medicaments.config.RabbitMQConfig;
import com.mediconnect.medicaments.entity.Stock;
import com.mediconnect.medicaments.producer.MedicamentProducer;
import com.mediconnect.medicaments.repository.StockRepository;
import lombok.AllArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Communication asynchrone : MS1 ecoute PrescriptionCreee (MS4).
 * Si le stock total du medicament (toutes pharmacies) est sous le seuil d'une pharmacie,
 * MS1 publie StockFaible pour cette pharmacie.
 */
@Component
@AllArgsConstructor
public class PrescriptionConsumer {

    StockRepository stockRepository;
    MedicamentProducer medicamentProducer;
    ObjectMapper objectMapper;

    /** MS4 : {"eventId":"...","date":"...","prescriptionId":6,"traitementId":2,"patientId":"P001","medicamentId":3,"frequenceParJour":2} */
    @RabbitListener(queues = RabbitMQConfig.PRESCRIPTION_CREEE_MS1)
    public void recevoirPrescriptionCreee(String message) {
        System.out.println("Message recu de RabbitMQ (prescriptionCreee.ms1) : " + message);
        try {
            JsonNode json = objectMapper.readTree(message);
            if (!json.path("medicamentId").canConvertToLong()) throw new IllegalArgumentException("medicamentId manquant");

            List<Stock> stocks = stockRepository.findByMedicamentId(json.get("medicamentId").asLong());
            int total = stocks.stream().mapToInt(Stock::getQuantite).sum();
            stocks.stream()
                    .filter(stock -> total <= stock.getSeuilAlerte())
                    .forEach(medicamentProducer::envoyerStockFaible);
        } catch (Exception e) {
            // Le consommateur ne doit jamais planter (Communication.md)
            System.out.println("Message ignore : " + e.getMessage());
        }
    }
}
