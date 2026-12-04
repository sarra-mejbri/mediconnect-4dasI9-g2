package org.example.rendezvous_mediconnect.repository;

import org.example.rendezvous_mediconnect.domain.RendezVous;
import org.example.rendezvous_mediconnect.domain.StatutRendezVous;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long> {
    List<RendezVous> findByPatientIdOrderByCreeLeDesc(String patientId);
    List<RendezVous> findByCreneauMedecinUserIdOrderByCreeLeDesc(String userId);
    boolean existsByCreneauMedecinId(Long medecinId);
    boolean existsByCreneauId(Long creneauId);

    @Query(value = "select * from rendez_vous where id = :id for update", nativeQuery = true)
    Optional<RendezVous> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        select count(r) from RendezVous r
        where r.creneau.medecin.id = :medecinId
          and r.statut <> :annule
          and r.creneau.debut < :fin
          and r.creneau.fin > :debut
          and (:excluId is null or r.id <> :excluId)
        """)
    long countChevauchements(@Param("medecinId") Long medecinId,
                             @Param("debut") LocalDateTime debut,
                             @Param("fin") LocalDateTime fin,
                             @Param("annule") StatutRendezVous annule,
                             @Param("excluId") Long excluId);
}
