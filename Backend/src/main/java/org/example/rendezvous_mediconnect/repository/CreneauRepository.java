package org.example.rendezvous_mediconnect.repository;

import org.example.rendezvous_mediconnect.domain.Creneau;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface CreneauRepository extends JpaRepository<Creneau, Long> {
    List<Creneau> findByMedecinIdOrderByDebutAsc(Long medecinId);
    boolean existsByMedecinId(Long medecinId);
    boolean existsByMedecinIdAndDebutLessThanAndFinGreaterThan(Long medecinId, java.time.LocalDateTime fin, java.time.LocalDateTime debut);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Creneau c where c.id = :id")
    Optional<Creneau> findByIdForUpdate(@Param("id") Long id);
}
