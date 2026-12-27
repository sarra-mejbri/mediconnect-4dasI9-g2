package tn.esprit.traitements.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.traitements.client.MedicamentClient;
import tn.esprit.traitements.dto.MedicamentDTO;
import tn.esprit.traitements.entity.Prescription;
import tn.esprit.traitements.entity.Prise;
import tn.esprit.traitements.entity.Rappel;
import tn.esprit.traitements.enums.StatutPrise;
import tn.esprit.traitements.enums.StatutTraitement;
import tn.esprit.traitements.enums.TypeRappel;
import tn.esprit.traitements.producer.PriseProducer;
import tn.esprit.traitements.repository.PriseRepository;
import tn.esprit.traitements.repository.RappelRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Taches planifiees de MS4 (activees par @EnableScheduling) :
 * 1. une prise non confirmee apres le delai passe en OUBLIEE -> evenement RabbitMQ vers MS7
 * 2. un rappel est cree pour le patient peu avant chaque prise
 */
@Component
@RequiredArgsConstructor
public class PriseScheduler {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final PriseRepository priseRepository;
    private final RappelRepository rappelRepository;
    private final PriseProducer priseProducer;
    private final MedicamentClient medicamentClient;

    /** Delai apres l'heure prevue avant de considerer la prise oubliee (heures) */
    @Value("${ms4.prises.delai-oubli-heures:2}")
    private int delaiOubliHeures;

    /** Le rappel est cree ce nombre de minutes avant la prise */
    @Value("${ms4.rappels.avance-minutes:30}")
    private int avanceMinutes;

    /** Toutes les minutes : prises PREVUE en retard -> OUBLIEE (+ evenement vers MS7) */
    @Scheduled(fixedRate = 60000, initialDelay = 30000)
    @Transactional
    public void marquerPrisesOubliees() {
        LocalDateTime limite = LocalDateTime.now().minusHours(delaiOubliHeures);
        List<Prise> enRetard = priseRepository.findByStatutAndDatePrevueBeforeAndPrescription_Traitement_Statut(
                StatutPrise.PREVUE, limite, StatutTraitement.EN_COURS);
        for (Prise prise : enRetard) {
            prise.setStatut(StatutPrise.OUBLIEE);
            priseRepository.save(prise);
            priseProducer.envoyerPriseOubliee(prise);
        }
        if (!enRetard.isEmpty()) {
            System.out.println(enRetard.size() + " prise(s) marquee(s) OUBLIEE automatiquement");
        }
    }

    /** Toutes les minutes : rappel pour les prises des prochaines minutes (un seul rappel par prise) */
    @Scheduled(fixedRate = 60000, initialDelay = 40000)
    @Transactional
    public void creerRappelsDePrise() {
        LocalDateTime maintenant = LocalDateTime.now().withNano(0);
        List<Prise> prochaines = priseRepository.findByStatutAndDatePrevueBetweenAndPrescription_Traitement_Statut(
                StatutPrise.PREVUE, maintenant, maintenant.plusMinutes(avanceMinutes), StatutTraitement.EN_COURS);
        for (Prise prise : prochaines) {
            if (rappelRepository.existsByPrise_Id(prise.getId())) continue;
            Prescription prescription = prise.getPrescription();
            Rappel rappel = Rappel.builder()
                    .patientId(prescription.getTraitement().getPatientId())
                    .type(TypeRappel.PRISE)
                    .dateEnvoi(maintenant)
                    .message("C'est bientôt l'heure de votre " + nomMedicament(prescription)
                            + " (" + prescription.getPosologie() + ") à " + prise.getDatePrevue().format(HEURE) + ".")
                    .envoye(true)
                    .prise(prise)
                    .build();
            rappelRepository.save(rappel);
            System.out.println("Rappel de prise cree pour le patient " + rappel.getPatientId());
        }
    }

    /** Nom du medicament demande a MS1 (OpenFeign), sinon texte generique */
    private String nomMedicament(Prescription prescription) {
        try {
            MedicamentDTO m = medicamentClient.findById(prescription.getMedicamentId());
            return m.getNom() + " " + m.getDosage();
        } catch (Exception e) {
            return "médicament";
        }
    }
}
