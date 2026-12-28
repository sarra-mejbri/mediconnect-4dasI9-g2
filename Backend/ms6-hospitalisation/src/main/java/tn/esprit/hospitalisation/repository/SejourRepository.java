package tn.esprit.hospitalisation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.hospitalisation.entity.Sejour;
import tn.esprit.hospitalisation.enums.StatutSejour;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SejourRepository extends JpaRepository<Sejour, Long> {
    List<Sejour> findByAdmission_Id(Long admissionId);
    Optional<Sejour> findByIdAndAdmission_Id(Long id, Long admissionId);
    List<Sejour> findByAdmission_IdAndStatut(Long admissionId, StatutSejour statut);
    List<Sejour> findByChambre_IdAndStatut(Long chambreId, StatutSejour statut);
    boolean existsByChambre_IdAndStatut(Long chambreId, StatutSejour statut);
    boolean existsByChambre_Id(Long chambreId);

    /** Un autre sejour occupe-t-il la chambre entre debut et fin ? (un sejour EN_COURS n'a pas de fin) */
    @Query("""
            select count(s) > 0 from Sejour s
            where s.chambre.id = :chambreId and s.id <> :sejourId and s.dateDebut < :fin
              and (s.statut = tn.esprit.hospitalisation.enums.StatutSejour.EN_COURS or s.dateFin > :debut)
            """)
    boolean existsChevauchement(@Param("chambreId") Long chambreId, @Param("sejourId") Long sejourId,
                                @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);

    long countByStatut(StatutSejour statut);
}
