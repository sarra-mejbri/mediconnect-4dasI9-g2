package org.example.rendezvous_mediconnect.repository;

import org.example.rendezvous_mediconnect.domain.Creneau;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CreneauRepository extends JpaRepository<Creneau, Long> {
    List<Creneau> findByMedecinIdOrderByDebutAsc(Long medecinId);
    boolean existsByMedecinId(Long medecinId);
    boolean existsByMedecinIdAndDebutLessThanAndFinGreaterThan(Long medecinId, java.time.LocalDateTime fin, java.time.LocalDateTime debut);

    @Query(value = "select * from creneaux where id = :id for update", nativeQuery = true)
    Optional<Creneau> findByIdForUpdate(@Param("id") Long id);
}
