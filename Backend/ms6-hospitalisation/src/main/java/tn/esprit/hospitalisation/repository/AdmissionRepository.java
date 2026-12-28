package tn.esprit.hospitalisation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.hospitalisation.entity.Admission;
import tn.esprit.hospitalisation.enums.StatutSejour;

import java.util.List;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {
    boolean existsByPatientIdAndStatut(String patientId, StatutSejour statut);
    List<Admission> findByPatientId(String patientId);
    List<Admission> findByStatut(StatutSejour statut);
    List<Admission> findByPatientIdAndStatut(String patientId, StatutSejour statut);

    long countByStatut(StatutSejour statut);
}
