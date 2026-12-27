package org.example.rendezvous_mediconnect.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_RESULTAT_DISPONIBLE_MS3 = "resultatDisponible.ms3";
    public static final String QUEUE_RDV_RESERVE_MS4 = "rendezVousReserve.ms4";
    public static final String QUEUE_RDV_RESERVE_MS7 = "rendezVousReserve.ms7";
    public static final String QUEUE_RDV_ANNULE_MS4 = "rendezVousAnnule.ms4";
    public static final String QUEUE_RDV_ANNULE_MS7 = "rendezVousAnnule.ms7";

    @Bean
    public Queue resultatDisponibleMs3Queue() {
        return new Queue(QUEUE_RESULTAT_DISPONIBLE_MS3, true);
    }

    @Bean
    public Queue rdvReserveMs4Queue() {
        return new Queue(QUEUE_RDV_RESERVE_MS4, true);
    }

    @Bean
    public Queue rdvReserveMs7Queue() {
        return new Queue(QUEUE_RDV_RESERVE_MS7, true);
    }

    @Bean
    public Queue rdvAnnuleMs4Queue() {
        return new Queue(QUEUE_RDV_ANNULE_MS4, true);
    }

    @Bean
    public Queue rdvAnnuleMs7Queue() {
        return new Queue(QUEUE_RDV_ANNULE_MS7, true);
    }
}
