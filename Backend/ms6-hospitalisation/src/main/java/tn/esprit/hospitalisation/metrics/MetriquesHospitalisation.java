package tn.esprit.hospitalisation.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.enums.TypeAdmission;
import tn.esprit.hospitalisation.enums.TypeSortie;
import tn.esprit.hospitalisation.repository.AdmissionRepository;
import tn.esprit.hospitalisation.repository.AlerteHospitalisationRepository;
import tn.esprit.hospitalisation.repository.ChambreRepository;
import tn.esprit.hospitalisation.repository.SejourRepository;
import tn.esprit.hospitalisation.repository.SortieRepository;

/**
 * Metriques metier de MS6, lues par Prometheus sur /actuator/prometheus et affichees dans Grafana.
 * Gauge = valeur actuelle, relue en base a chaque passage de Prometheus. Counter = total depuis le demarrage.
 * Ce sont seulement des nombres : aucune donnee de patient.
 */
@Component
public class MetriquesHospitalisation {

    private static final String ADMISSIONS = "hospitalisation.admissions";
    private static final String SORTIES = "hospitalisation.sorties";

    private final MeterRegistry registry;

    public MetriquesHospitalisation(MeterRegistry registry, AdmissionRepository admissions, SejourRepository sejours,
                                    ChambreRepository chambres, SortieRepository sorties,
                                    AlerteHospitalisationRepository alertes) {
        this.registry = registry;

        Gauge.builder("hospitalisation.patients.hospitalises", () -> admissions.countByStatut(StatutSejour.EN_COURS))
                .description("Patients actuellement hospitalises").register(registry);
        // Une chambre occupee = un sejour EN_COURS
        Gauge.builder("hospitalisation.chambres", () -> sejours.countByStatut(StatutSejour.EN_COURS))
                .tag("etat", "occupee").description("Chambres par etat").register(registry);
        Gauge.builder("hospitalisation.chambres", () -> chambres.count() - sejours.countByStatut(StatutSejour.EN_COURS))
                .tag("etat", "libre").description("Chambres par etat").register(registry);
        Gauge.builder("hospitalisation.alertes.en.attente", () -> alertes.countByTraitee(false))
                .description("Alertes de resultat critique a traiter").register(registry);
        Gauge.builder("hospitalisation.rendezvous.a.planifier", sorties::countByRendezVousIdIsNull)
                .description("Sorties sans rendez-vous de suivi dans MS3").register(registry);

        // Compteurs crees a 0 des le demarrage : la premiere admission est visible dans Grafana
        for (TypeAdmission type : TypeAdmission.values()) compteur(ADMISSIONS, type);
        for (TypeSortie type : TypeSortie.values()) compteur(SORTIES, type);
    }

    public void admissionCreee(TypeAdmission type) {
        compteur(ADMISSIONS, type).increment();
    }

    public void sortieEnregistree(TypeSortie type) {
        compteur(SORTIES, type).increment();
    }

    private Counter compteur(String nom, Enum<?> type) {
        return registry.counter(nom, "type", type.name());
    }
}
