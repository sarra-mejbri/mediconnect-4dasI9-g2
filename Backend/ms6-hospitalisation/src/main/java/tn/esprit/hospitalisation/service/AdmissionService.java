package tn.esprit.hospitalisation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.hospitalisation.entity.Admission;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.exception.ResourceNotFoundException;
import tn.esprit.hospitalisation.repository.AdmissionRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdmissionService {

    private final AdmissionRepository repository;

    @Transactional
    public Admission create(Admission a) {
        a.setId(null);
        if (a.getDateAdmission() == null) a.setDateAdmission(LocalDateTime.now());
        a.setStatut(StatutSejour.EN_COURS);
        return repository.save(a);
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
