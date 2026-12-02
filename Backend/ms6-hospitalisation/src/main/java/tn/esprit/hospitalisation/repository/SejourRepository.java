package tn.esprit.hospitalisation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.hospitalisation.entity.Sejour;
import tn.esprit.hospitalisation.enums.StatutSejour;

import java.util.List;
import java.util.Optional;

public interface SejourRepository extends JpaRepository<Sejour, Long> {
    List<Sejour> findByAdmission_Id(Long admissionId);
    Optional<Sejour> findByIdAndAdmission_Id(Long id, Long admissionId);
    List<Sejour> findByAdmission_IdAndStatut(Long admissionId, StatutSejour statut);
    List<Sejour> findByChambre_IdAndStatut(Long chambreId, StatutSejour statut);
    boolean existsByChambre_IdAndStatut(Long chambreId, StatutSejour statut);
    boolean existsByChambre_Id(Long chambreId);
}
