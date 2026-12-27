package tn.esprit.hospitalisation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.hospitalisation.entity.Admission;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.exception.ConflictException;
import tn.esprit.hospitalisation.exception.ResourceNotFoundException;
import tn.esprit.hospitalisation.repository.AdmissionRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdmissionService {

    private final AdmissionRepository repository;
    private final AlerteHospitalisationService alerteService;

    @Transactional
    public Admission create(Admission a) {
        a.setId(null);
        verifierPasDejaHospitalise(a.getPatientId());
        if (a.getDateAdmission() == null) a.setDateAdmission(LocalDateTime.now());
        a.setStatut(StatutSejour.EN_COURS);
        alerteService.traiterAlertesDuPatient(a.getPatientId());
        return repository.save(a);
    }

    /** Un patient n'a qu'une seule admission EN_COURS a la fois */
    public void verifierPasDejaHospitalise(String patientId) {
        if (repository.existsByPatientIdAndStatut(patientId, StatutSejour.EN_COURS)) {
            throw new ConflictException("Ce patient est déjà hospitalisé : enregistrez d'abord sa sortie");
        }
    }

    public List<Admission> findAll(String patientId, StatutSejour statut) {
        if (patientId != null && statut != null) return repository.findByPatientIdAndStatut(patientId, statut);
        if (patientId != null) return repository.findByPatientId(patientId);
        if (statut != null) return repository.findByStatut(statut);
        return repository.findAll();
    }

    public Admission findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Admission", id));
    }

    @Transactional
    public Admission update(Long id, Admission data) {
        Admission a = findById(id);
        if (a.getStatut() == StatutSejour.EN_COURS && !data.getPatientId().equals(a.getPatientId())) {
            verifierPasDejaHospitalise(data.getPatientId());
        }
        a.setPatientId(data.getPatientId());
        a.setMedecinId(data.getMedecinId());
        if (data.getDateAdmission() != null) a.setDateAdmission(data.getDateAdmission());
        a.setMotif(data.getMotif());
        a.setType(data.getType());
        return repository.save(a);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findById(id));
    }
}
