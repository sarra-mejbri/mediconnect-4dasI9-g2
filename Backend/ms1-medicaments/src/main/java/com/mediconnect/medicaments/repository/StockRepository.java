package com.mediconnect.medicaments.repository;

import com.mediconnect.medicaments.entity.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {

    // Keywords Spring Data JPA
    List<Stock> findByPharmacieId(Long pharmacieId);

    List<Stock> findByMedicamentId(Long medicamentId);

    Stock findByPharmacieIdAndMedicamentId(Long pharmacieId, Long medicamentId);

    List<Stock> findByQuantiteLessThanEqual(int seuil);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findWithLockById(Long id);
}
