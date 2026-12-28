package com.mediconnect.ms2.repository;

import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.enums.StatutDemande;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DemandeAnalyseRepository extends JpaRepository<DemandeAnalyse, Long> {

    List<DemandeAnalyse> findByPatientId(String patientId);

    List<DemandeAnalyse> findByStatut(StatutDemande statut);

    List<DemandeAnalyse> findByPatientIdAndStatut(String patientId, StatutDemande statut);

    List<DemandeAnalyse> findByLaboratoire_Id(Long laboratoireId);

    boolean existsByLaboratoire_Id(Long laboratoireId);

    boolean existsByEventId(String eventId);
}
