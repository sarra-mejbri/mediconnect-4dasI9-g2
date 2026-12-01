package tn.esprit.hospitalisation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.hospitalisation.entity.Admission;
import tn.esprit.hospitalisation.entity.Sortie;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.exception.ConflictException;
import tn.esprit.hospitalisation.exception.ResourceNotFoundException;
import tn.esprit.hospitalisation.repository.AdmissionRepository;
import tn.esprit.hospitalisation.repository.SortieRepository;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class SortieService {

    private final SortieRepository repository;
    private final AdmissionRepository admissionRepository;
    private final AdmissionService admissionService;
    private final SejourService sejourService;

    public Sortie findByAdmission(Long admissionId) {
        admissionService.findById(admissionId);
        return repository.findByAdmission_Id(admissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sortie de l'admission", admissionId));
    }

    @Transactional
    public Sortie create(Long admissionId, Sortie sortie) {
        Admission admission = admissionService.findById(admissionId);
        if (repository.existsByAdmission_Id(admissionId) || admission.getStatut() == StatutSejour.TERMINE) {
            throw new ConflictException("Le patient de l'admission " + admissionId + " est déjà sorti");
        }
        sortie.setId(null);
        if (sortie.getDateSortie() == null) sortie.setDateSortie(LocalDateTime.now());
        sortie.setAdmission(admission);
        sejourService.terminerSejoursEnCours(admissionId, sortie.getDateSortie());
        Sortie saved = repository.save(sortie);
        admission.setStatut(StatutSejour.TERMINE);
        admission.setSortie(saved);
        admissionRepository.save(admission);
        return saved;
    }

    @Transactional
    public Sortie update(Long admissionId, Sortie data) {
        Sortie s = findByAdmission(admissionId);
        if (data.getDateSortie() != null) s.setDateSortie(data.getDateSortie());
        s.setObservation(data.getObservation());
        s.setType(data.getType());
        return repository.save(s);
    }

    @Transactional
    public void delete(Long admissionId) {
        Sortie s = findByAdmission(admissionId);
        Admission admission = s.getAdmission();
        admission.setSortie(null);
        admission.setStatut(StatutSejour.EN_COURS);
        admissionRepository.save(admission);
    }
}
