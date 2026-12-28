package com.mediconnect.ms2.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Communication asynchrone (RabbitMQ) : queues utilisees par MS2.
 * Voir Documentation/Communication.md (une queue par consommateur).
 */
@Configuration
public class RabbitMQConfig {

    // ---- Queues dans lesquelles MS2 publie ResultatDisponible (une par consommateur) ----
    public static final String RESULTAT_DISPONIBLE_MS3 = "resultatDisponible.ms3";
    public static final String RESULTAT_DISPONIBLE_MS4 = "resultatDisponible.ms4";
    public static final String RESULTAT_DISPONIBLE_MS6 = "resultatDisponible.ms6";
    public static final String RESULTAT_DISPONIBLE_MS7 = "resultatDisponible.ms7";

    public static final List<String> QUEUES_RESULTAT_DISPONIBLE = List.of(
            RESULTAT_DISPONIBLE_MS3, RESULTAT_DISPONIBLE_MS4, RESULTAT_DISPONIBLE_MS6, RESULTAT_DISPONIBLE_MS7);

    // ---- Queue ecoutee par MS2 (MS2 = consommateur : c'est lui qui la declare) ----
    public static final String ADMISSION_CREEE_MS2 = "admissionCreee.ms2"; // producteur : MS6

    @Bean
    public Queue admissionCreeeQueue() {
        return new Queue(ADMISSION_CREEE_MS2, true);
    }

    /**
     * Normalement declarees par les consommateurs. On les declare aussi ici (memes parametres)
     * pour que les messages soient conserves meme si un consommateur n'a encore jamais demarre.
     */
    @Bean
    public Queue resultatDisponibleMs3Queue() {
        return new Queue(RESULTAT_DISPONIBLE_MS3, true);
    }

    @Bean
    public Queue resultatDisponibleMs4Queue() {
        return new Queue(RESULTAT_DISPONIBLE_MS4, true);
    }

    @Bean
    public Queue resultatDisponibleMs6Queue() {
        return new Queue(RESULTAT_DISPONIBLE_MS6, true);
    }

    @Bean
    public Queue resultatDisponibleMs7Queue() {
        return new Queue(RESULTAT_DISPONIBLE_MS7, true);
    }
}
