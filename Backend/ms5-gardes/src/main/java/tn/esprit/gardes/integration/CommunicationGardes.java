package tn.esprit.gardes.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.gardes.entity.Garde;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
@Slf4j
public class CommunicationGardes {
    private static final String STOCK = "stockFaible.ms5";
    private static final String GARDE = "gardePlanifiee.ms7";
    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper;
    private final AlertesStock alertes;

    @Bean
    Queue stockFaible() {
        return QueueBuilder.durable(STOCK).build();
    }

    @Bean
    Queue gardePlanifiee() {
        return QueueBuilder.durable(GARDE).build();
    }

    public record GardePlanifiee(UUID eventId, LocalDateTime date, Long gardeId, Long pharmacieId,
                                 String zone, LocalDate dateGarde, LocalTime heureDebut, LocalTime heureFin) {
        public GardePlanifiee(Garde garde) {
            this(UUID.randomUUID(), LocalDateTime.now().withNano(0), garde.getId(), garde.getPharmacieId(),
                    garde.getZone().getNom(), garde.getDate(), garde.getHeureDebut(), garde.getHeureFin());
        }
    }

    @TransactionalEventListener
    public void publier(GardePlanifiee garde) {
        try {
            rabbit.convertAndSend(GARDE, mapper.writeValueAsString(garde));
        } catch (JsonProcessingException | org.springframework.amqp.AmqpException ex) {
            log.error("Publication impossible pour la garde {}", garde.gardeId(), ex);
        }
    }

    @RabbitListener(queues = STOCK)
    public void recevoir(String json) {
        try {
            AlerteStock alerte = mapper.readValue(json, AlerteStock.class);
            if (alerte == null || !alerte.valide()) {
                log.warn("Événement StockFaible incomplet");
                return;
            }
            if (!alertes.existsById(alerte.eventId)) {
                alertes.save(alerte);
            }
        } catch (JsonProcessingException ex) {
            log.warn("Événement StockFaible illisible");
        }
    }

    public boolean stockFaible(Long pharmacieId) {
        LocalDateTime maintenant = LocalDateTime.now();
        return alertes.existsByPharmacieIdAndDateGreaterThanAndDateLessThanEqual(
                pharmacieId, maintenant.minusHours(24), maintenant);
    }
}

@Entity
@Table(name = "alertes_stock")
class AlerteStock {
    @Id
    public UUID eventId;
    @Column(nullable = false)
    public Long pharmacieId;
    @Column(nullable = false)
    public Long medicamentId;
    @Column(nullable = false)
    public Integer quantite;
    @Column(nullable = false)
    public LocalDateTime date;

    boolean valide() {
        return eventId != null && pharmacieId != null && medicamentId != null
                && quantite != null && quantite >= 0 && date != null;
    }
}

interface AlertesStock extends JpaRepository<AlerteStock, UUID> {
    boolean existsByPharmacieIdAndDateGreaterThanAndDateLessThanEqual(
            Long pharmacieId, LocalDateTime debut, LocalDateTime fin);
}
