package tn.esprit.hospitalisation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.hospitalisation.entity.AlerteHospitalisation;

import java.util.List;

public interface AlerteHospitalisationRepository extends JpaRepository<AlerteHospitalisation, Long> {
    boolean existsByEventId(String eventId);
    List<AlerteHospitalisation> findByTraiteeOrderByDateDesc(boolean traitee);
    List<AlerteHospitalisation> findByPatientIdAndTraiteeOrderByDateDesc(String patientId, boolean traitee);

    long countByTraitee(boolean traitee);
}
