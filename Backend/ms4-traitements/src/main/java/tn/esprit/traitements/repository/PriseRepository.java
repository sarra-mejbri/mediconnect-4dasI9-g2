package tn.esprit.traitements.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.traitements.entity.Prise;

import tn.esprit.traitements.enums.StatutPrise;
import tn.esprit.traitements.enums.StatutTraitement;

import java.time.LocalDateTime;
import java.util.List;

public interface PriseRepository extends JpaRepository<Prise, Long> {
    List<Prise> findByPrescription_Id(Long prescriptionId);
    List<Prise> findByPrescription_Traitement_Id(Long traitementId);

    /** Prises encore PREVUE dont l'heure est depassee (traitement en cours) */
    List<Prise> findByStatutAndDatePrevueBeforeAndPrescription_Traitement_Statut(
            StatutPrise statut, LocalDateTime date, StatutTraitement statutTraitement);

    /** Prises PREVUE dans un intervalle de temps (traitement en cours) */
    List<Prise> findByStatutAndDatePrevueBetweenAndPrescription_Traitement_Statut(
            StatutPrise statut, LocalDateTime debut, LocalDateTime fin, StatutTraitement statutTraitement);
}
