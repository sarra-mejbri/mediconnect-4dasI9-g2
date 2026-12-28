package tn.esprit.hospitalisation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.hospitalisation.entity.Sortie;

import java.util.Optional;

public interface SortieRepository extends JpaRepository<Sortie, Long> {
    Optional<Sortie> findByAdmission_Id(Long admissionId);
    boolean existsByAdmission_Id(Long admissionId);

    long countByRendezVousIdIsNull();
}
