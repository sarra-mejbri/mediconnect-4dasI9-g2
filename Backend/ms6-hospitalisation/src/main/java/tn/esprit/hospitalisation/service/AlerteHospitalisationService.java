package tn.esprit.hospitalisation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.hospitalisation.entity.AlerteHospitalisation;
import tn.esprit.hospitalisation.exception.ResourceNotFoundException;
import tn.esprit.hospitalisation.repository.AlerteHospitalisationRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AlerteHospitalisationService {

    private final AlerteHospitalisationRepository repository;

    public List<AlerteHospitalisation> findAll(String patientId, boolean traitee) {
        return patientId == null
                ? repository.findByTraiteeOrderByDateDesc(traitee)
                : repository.findByPatientIdAndTraiteeOrderByDateDesc(patientId, traitee);
    }

    /** Le medecin ignore l'alerte : elle reste en base mais n'est plus a traiter */
    @Transactional
    public AlerteHospitalisation marquerTraitee(Long id) {
        AlerteHospitalisation alerte = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alerte", id));
        alerte.setTraitee(true);
        return repository.save(alerte);
    }

    /** Le patient est admis : ses alertes en attente sont traitees */
    @Transactional
    public void traiterAlertesDuPatient(String patientId) {
        List<AlerteHospitalisation> alertes = findAll(patientId, false);
        alertes.forEach(a -> a.setTraitee(true));
        repository.saveAll(alertes);
    }
}
