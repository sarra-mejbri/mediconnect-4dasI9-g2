package com.mediconnect.medicaments.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Communication asynchrone (RabbitMQ) : queues utilisees par MS1.
 * Voir Documentation/Communication.md (une queue par consommateur).
 */
@Configuration
public class RabbitMQConfig {

    // ---- Queues dans lesquelles MS1 publie ----
    public static final String RESERVATION_CREEE_MS7 = "reservationCreee.ms7";
    public static final String STOCK_FAIBLE_MS5 = "stockFaible.ms5"; // declaree par MS5 (consommateur)
    public static final String STOCK_FAIBLE_MS7 = "stockFaible.ms7";

    // ---- Queue ecoutee par MS1 (MS1 = consommateur : c'est lui qui la declare) ----
    public static final String PRESCRIPTION_CREEE_MS1 = "prescriptionCreee.ms1"; // producteur : MS4

    @Bean
    public Queue prescriptionCreeeQueue() {
        return new Queue(PRESCRIPTION_CREEE_MS1, true);
    }

    /** Declarees aussi ici, comme MS4 et MS6 : les messages sont conserves tant que MS7 n'est pas demarre. */
    @Bean
    public Queue reservationCreeeMs7Queue() {
        return new Queue(RESERVATION_CREEE_MS7, true);
    }

    @Bean
    public Queue stockFaibleMs7Queue() {
        return new Queue(STOCK_FAIBLE_MS7, true);
    }
}
