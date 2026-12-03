package org.example.rendezvous_mediconnect.repository;

import org.example.rendezvous_mediconnect.domain.Medecin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface MedecinRepository extends JpaRepository<Medecin, Long> {
    List<Medecin> findBySpecialiteContainingIgnoreCaseAndVilleContainingIgnoreCase(String specialite, String ville);
    boolean existsByUserId(String userId);
    boolean existsByUserIdAndIdNot(String userId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medecin m where m.id = :id")
    Optional<Medecin> findByIdForUpdate(@Param("id") Long id);
}
