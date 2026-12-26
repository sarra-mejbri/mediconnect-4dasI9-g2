package tn.esprit.traitements.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Communication asynchrone (RabbitMQ) : queues utilisees par MS4.
 * Voir Documentation/Communication.md (une queue par consommateur).
 */
@Configuration
public class RabbitMQConfig {

    // ---- Queues dans lesquelles MS4 publie (consommateur : MS7) ----
    public static final String PRISE_CONFIRMEE_MS7 = "priseConfirmee.ms7";
    public static final String PRISE_OUBLIEE_MS7 = "priseOubliee.ms7";
    // ---- Queue dans laquelle MS4 publie (consommateur : MS1, qui la declare) ----
    public static final String PRESCRIPTION_CREEE_MS1 = "prescriptionCreee.ms1";

    // ---- Queues ecoutees par MS4 (MS4 = consommateur : c'est lui qui les declare) ----
    public static final String RESULTAT_DISPONIBLE_MS4 = "resultatDisponible.ms4";   // producteur : MS2
    public static final String RENDEZ_VOUS_RESERVE_MS4 = "rendezVousReserve.ms4";   // producteur : MS3
    public static final String RENDEZ_VOUS_ANNULE_MS4 = "rendezVousAnnule.ms4";     // producteur : MS3

    /**
     * Normalement declarees par MS7 (le consommateur). On les declare aussi ici pour que
     * les messages restent visibles dans RabbitMQ tant que MS7 n'est pas pret.
     * Queue durable : sa definition survit au redemarrage du broker.
     */
    @Bean
    public Queue priseConfirmeeQueue() {
        return new Queue(PRISE_CONFIRMEE_MS7, true);
    }

    @Bean
    public Queue priseOublieeQueue() {
        return new Queue(PRISE_OUBLIEE_MS7, true);
    }

    @Bean
    public Queue resultatDisponibleQueue() {
        return new Queue(RESULTAT_DISPONIBLE_MS4, true);
    }

    @Bean
    public Queue rendezVousReserveQueue() {
        return new Queue(RENDEZ_VOUS_RESERVE_MS4, true);
    }

    @Bean
    public Queue rendezVousAnnuleQueue() {
        return new Queue(RENDEZ_VOUS_ANNULE_MS4, true);
    }
}