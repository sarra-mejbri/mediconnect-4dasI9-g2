package com.mediconnect.medicaments.repository;

import com.mediconnect.medicaments.entity.Reservation;
import com.mediconnect.medicaments.entity.StatutReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // Keywords Spring Data JPA
    List<Reservation> findByPatientId(String patientId);

    List<Reservation> findByStatut(StatutReservation statut);

    List<Reservation> findByPatientIdAndStatut(String patientId, StatutReservation statut);

    List<Reservation> findByOrderByCreeLeDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findWithLockById(Long id);

    boolean existsByPatientIdAndStockIdAndStatutIn(String patientId, Long stockId, List<StatutReservation> statuts);
}
