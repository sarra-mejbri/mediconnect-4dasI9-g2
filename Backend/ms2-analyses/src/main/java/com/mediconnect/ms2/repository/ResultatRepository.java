package com.mediconnect.ms2.repository;

import com.mediconnect.ms2.entity.Resultat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResultatRepository extends JpaRepository<Resultat, Long> {

    Optional<Resultat> findByAnalyse_Id(Long analyseId);

    boolean existsByAnalyse_Id(Long analyseId);
}
