package tn.esprit.hospitalisation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.hospitalisation.dto.SejourRequest;
import tn.esprit.hospitalisation.entity.Admission;
import tn.esprit.hospitalisation.entity.Chambre;
import tn.esprit.hospitalisation.entity.Sejour;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.exception.ConflictException;
import tn.esprit.hospitalisation.exception.ResourceNotFoundException;
import tn.esprit.hospitalisation.repository.SejourRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SejourService {

    private final SejourRepository repository;
    private final AdmissionService admissionService;
    private final ChambreService chambreService;

    public List<Sejour> findByAdmission(Long admissionId) {
        admissionService.findById(admissionId);
        return repository.findByAdmission_Id(admissionId);
    }

    public Sejour findById(Long admissionId, Long sejourId) {
        admissionService.findById(admissionId);
        return repository.findByIdAndAdmission_Id(sejourId, admissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Séjour", sejourId));
    }

    @Transactional
    public Sejour create(Long admissionId, SejourRequest request) {
        Admission admission = admissionService.findById(admissionId);
        if (admission.getStatut() == StatutSejour.TERMINE) {
            throw new ConflictException("Le patient de l'admission " + admissionId + " est déjà sorti");
        }
        Chambre chambre = chambreService.findById(request.chambreId());
        if (chambreService.isOccupied(chambre.getId())) {
            throw new ConflictException("La chambre " + chambre.getNumero() + " est déjà occupée");
        }
        LocalDateTime debut = request.dateDebut() != null ? request.dateDebut() : LocalDateTime.now();
        terminerSejoursEnCours(admissionId, debut);
        Sejour sejour = Sejour.builder()
                .admission(admission)
                .chambre(chambre)
                .dateDebut(debut)
                .statut(StatutSejour.EN_COURS)
                .build();
        return repository.save(sejour);
    }

    @Transactional
    public Sejour update(Long admissionId, Long sejourId, Sejour data) {
        Sejour s = findById(admissionId, sejourId);
        if (data.getDateDebut() != null) s.setDateDebut(data.getDateDebut());
        s.setDateFin(data.getDateFin());
        if (data.getStatut() != null) s.setStatut(data.getStatut());
        return repository.save(s);
    }

    @Transactional
    public void delete(Long admissionId, Long sejourId) {
        repository.delete(findById(admissionId, sejourId));
    }

    @Transactional
    public void terminerSejoursEnCours(Long admissionId, LocalDateTime fin) {
        repository.findByAdmission_IdAndStatut(admissionId, StatutSejour.EN_COURS).forEach(s -> {
            s.setDateFin(fin);
            s.setStatut(StatutSejour.TERMINE);
            repository.save(s);
        });
    }
}
