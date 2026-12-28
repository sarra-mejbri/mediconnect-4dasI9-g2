package org.example.rendezvous_mediconnect.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Queues utilisees par MS3 (une queue par consommateur, voir Documentation/Communication.md). */
@Configuration
public class RabbitMQConfig {

    // ---- Queues dans lesquelles MS3 publie : declarees par leurs consommateurs (MS4 et MS7) ----
    public static final String QUEUE_RDV_RESERVE_MS4 = "rendezVousReserve.ms4";
    public static final String QUEUE_RDV_RESERVE_MS7 = "rendezVousReserve.ms7";
    public static final String QUEUE_RDV_ANNULE_MS4 = "rendezVousAnnule.ms4";
    public static final String QUEUE_RDV_ANNULE_MS7 = "rendezVousAnnule.ms7";

    // ---- Queue ecoutee par MS3 : la seule que MS3 declare ----
    public static final String QUEUE_RESULTAT_DISPONIBLE_MS3 = "resultatDisponible.ms3"; // producteur : MS2

    @Bean
    public Queue resultatDisponibleMs3Queue() {
        return new Queue(QUEUE_RESULTAT_DISPONIBLE_MS3, true);
    }
}
