package tn.esprit.hospitalisation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.hospitalisation.dto.SortieRequest;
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
    public Sortie create(Long admissionId, SortieRequest request) {
        Admission admission = admissionService.findById(admissionId);
        if (repository.existsByAdmission_Id(admissionId) || admission.getStatut() == StatutSejour.TERMINE) {
            throw new ConflictException("Le patient de l'admission " + admissionId + " est déjà sorti");
        }
        Sortie sortie = Sortie.builder()
                .dateSortie(request.dateSortie() != null ? request.dateSortie() : LocalDateTime.now())
                .observation(request.observation())
                .type(request.type())
                .admission(admission)
                .build();
        sejourService.terminerSejoursEnCours(admissionId, sortie.getDateSortie());
        Sortie saved = repository.save(sortie);
        admission.setStatut(StatutSejour.TERMINE);
        admission.setSortie(saved);
        admissionRepository.save(admission);
        return saved;
    }

    @Transactional
    public Sortie update(Long admissionId, SortieRequest data) {
        Sortie s = findByAdmission(admissionId);
        if (data.dateSortie() != null && !data.dateSortie().equals(s.getDateSortie())) {
            sejourService.deplacerFinSejour(admissionId, s.getDateSortie(), data.dateSortie());
            s.setDateSortie(data.dateSortie());
        }
        s.setObservation(data.observation());
        s.setType(data.type());
        return repository.save(s);
    }

    @Transactional
    public Sortie enregistrerRendezVous(Long admissionId, Long rendezVousId) {
        Sortie s = findByAdmission(admissionId);
        s.setRendezVousId(rendezVousId);
        return repository.save(s);
    }

    @Transactional
    public void delete(Long admissionId) {
        Sortie s = findByAdmission(admissionId);
        Admission admission = s.getAdmission();
        admissionService.verifierPasDejaHospitalise(admission.getPatientId()); // readmis depuis cette sortie
        sejourService.rouvrirSejourTermineParSortie(admissionId, s.getDateSortie());
        admission.setSortie(null);
        admission.setStatut(StatutSejour.EN_COURS);
        admissionRepository.save(admission);
    }
}
