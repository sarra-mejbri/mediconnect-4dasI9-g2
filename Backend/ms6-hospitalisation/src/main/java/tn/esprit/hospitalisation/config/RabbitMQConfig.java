package tn.esprit.hospitalisation.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Communication asynchrone (RabbitMQ) : queues utilisees par MS6.
 * Voir Documentation/Communication.md (une queue par consommateur).
 */
@Configuration
public class RabbitMQConfig {

    // ---- Queues dans lesquelles MS6 publie ----
    public static final String ADMISSION_CREEE_MS2 = "admissionCreee.ms2";       // declaree par MS2 (consommateur)
    public static final String ADMISSION_CREEE_MS7 = "admissionCreee.ms7";
    public static final String SORTIE_ENREGISTREE_MS7 = "sortieEnregistree.ms7";

    // ---- Queue ecoutee par MS6 (MS6 = consommateur : c'est lui qui la declare) ----
    public static final String RESULTAT_DISPONIBLE_MS6 = "resultatDisponible.ms6"; // producteur : MS2

    @Bean
    public Queue resultatDisponibleQueue() {
        return new Queue(RESULTAT_DISPONIBLE_MS6, true);
    }

    /**
     * Normalement declarees par MS7 (le consommateur). On les declare aussi ici, comme MS4,
     * pour que les messages soient conserves tant que MS7 n'est pas demarre.
     */
    @Bean
    public Queue admissionCreeeMs7Queue() {
        return new Queue(ADMISSION_CREEE_MS7, true);
    }

    @Bean
    public Queue sortieEnregistreeMs7Queue() {
        return new Queue(SORTIE_ENREGISTREE_MS7, true);
    }
}
