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
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SejourService {

    /** Fin d'un sejour EN_COURS pour la recherche de chevauchement */
    private static final LocalDateTime SANS_FIN = LocalDateTime.of(9999, 12, 31, 0, 0);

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
        Chambre chambre = chambreService.findByIdForUpdate(request.chambreId());
        LocalDateTime debut = request.dateDebut() != null ? request.dateDebut() : LocalDateTime.now();
        if (chambreService.isOccupied(chambre.getId())) {
            throw new ConflictException("La chambre " + chambre.getNumero() + " est déjà occupée");
        }
        verifierChambreLibre(chambre, -1L, debut, SANS_FIN);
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
        LocalDateTime debut = data.getDateDebut() != null ? data.getDateDebut() : s.getDateDebut();
        // Sans statut, une date de fin termine le sejour
        StatutSejour statut = data.getStatut() != null ? data.getStatut()
                : data.getDateFin() != null ? StatutSejour.TERMINE : s.getStatut();

        LocalDateTime fin = null; // un sejour EN_COURS n'a pas de date de fin
        if (statut == StatutSejour.TERMINE) {
            fin = data.getDateFin() != null ? data.getDateFin()
                    : s.getDateFin() != null ? s.getDateFin() : LocalDateTime.now();
            if (debut != null && fin.isBefore(debut)) {
                throw new ConflictException("La date de fin du séjour précède sa date de début");
            }
        } else if (s.getStatut() != StatutSejour.EN_COURS) {
            verifierReouverture(s);
        }

        Chambre chambre = chambreService.findByIdForUpdate(s.getChambre().getId());
        verifierChambreLibre(chambre, sejourId, debut, fin != null ? fin : SANS_FIN);
        s.setDateDebut(debut);
        s.setDateFin(fin);
        s.setStatut(statut);
        return repository.save(s);
    }

    /** Un sejour termine ne redevient EN_COURS que si le patient est encore hospitalise et sans autre chambre */
    private void verifierReouverture(Sejour s) {
        Admission admission = s.getAdmission();
        if (admission.getStatut() == StatutSejour.TERMINE) {
            throw new ConflictException("Le patient de l'admission " + admission.getId() + " est déjà sorti");
        }
        if (!repository.findByAdmission_IdAndStatut(admission.getId(), StatutSejour.EN_COURS).isEmpty()) {
            throw new ConflictException("Le patient de l'admission " + admission.getId() + " occupe déjà une autre chambre");
        }
    }

    private void verifierChambreLibre(Chambre chambre, Long sejourId, LocalDateTime debut, LocalDateTime fin) {
        if (debut != null && repository.existsChevauchement(chambre.getId(), sejourId, debut, fin)) {
            throw new ConflictException("La chambre " + chambre.getNumero() + " est déjà occupée sur cette période");
        }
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

    /**
     * Annulation d'une sortie : le sejour que la sortie avait termine redevient EN_COURS.
     * Si sa chambre a ete reprise entre-temps, il reste TERMINE et une autre chambre est a attribuer.
     */
    @Transactional
    public void rouvrirSejourTermineParSortie(Long admissionId, LocalDateTime dateSortie) {
        sejourTermineParSortie(admissionId, dateSortie).ifPresent(s -> {
            chambreService.findByIdForUpdate(s.getChambre().getId());
            if (repository.existsChevauchement(s.getChambre().getId(), s.getId(), s.getDateDebut(), SANS_FIN)) return;
            s.setDateFin(null);
            s.setStatut(StatutSejour.EN_COURS);
            repository.save(s);
        });
    }

    /** Date de sortie corrigee : la fin du sejour termine par cette sortie est corrigee aussi */
    @Transactional
    public void deplacerFinSejour(Long admissionId, LocalDateTime ancienneDate, LocalDateTime nouvelleDate) {
        sejourTermineParSortie(admissionId, ancienneDate).ifPresent(s -> {
            Sejour data = new Sejour();
            data.setStatut(StatutSejour.TERMINE);
            data.setDateFin(nouvelleDate);
            update(admissionId, s.getId(), data);
        });
    }

    private Optional<Sejour> sejourTermineParSortie(Long admissionId, LocalDateTime dateSortie) {
        return repository.findByAdmission_IdAndStatut(admissionId, StatutSejour.TERMINE).stream()
                .filter(s -> s.getDateDebut() != null && s.getDateFin() != null && s.getDateFin().equals(dateSortie))
                .max(Comparator.comparing(Sejour::getDateDebut).thenComparing(Sejour::getId));
    }
}
