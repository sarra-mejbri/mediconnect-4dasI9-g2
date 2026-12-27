package com.mediconnect.ms2.repository;

import com.mediconnect.ms2.entity.Analyse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnalyseRepository extends JpaRepository<Analyse, Long> {

    List<Analyse> findByDemande_Id(Long demandeId);
}
