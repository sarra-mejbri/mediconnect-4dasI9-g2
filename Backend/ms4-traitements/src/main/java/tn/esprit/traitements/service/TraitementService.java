package tn.esprit.traitements.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.traitements.entity.Traitement;
import tn.esprit.traitements.enums.StatutTraitement;
import tn.esprit.traitements.exception.RegleMetierException;
import tn.esprit.traitements.exception.ResourceNotFoundException;
import tn.esprit.traitements.repository.TraitementRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TraitementService {

    private final TraitementRepository repository;

    public Traitement create(Traitement t) {
        t.setId(null);
        verifierDates(t);
        if (t.getStatut() == null) t.setStatut(StatutTraitement.EN_COURS);
        return repository.save(t);
    }

    public List<Traitement> findAll(String patientId) {
        return patientId == null ? repository.findAll() : repository.findByPatientId(patientId);
    }

    public Traitement findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Traitement", id));
    }

    public Traitement update(Long id, Traitement data) {
        Traitement t = findById(id);
        t.setPatientId(data.getPatientId());
        t.setMedecinId(data.getMedecinId());
        t.setDateDebut(data.getDateDebut());
        t.setDateFin(data.getDateFin());
        if (data.getStatut() != null) {
            verifierChangementStatut(t.getStatut(), data.getStatut());
            t.setStatut(data.getStatut());
        }
        verifierDates(t);
        return repository.save(t);
    }

    public void delete(Long id) {
        repository.delete(findById(id)); // supprime aussi ses prescriptions et prises (cascade)
    }

    /**
     * Regle metier (A) : un traitement TERMINE ou ANNULE est clos, son statut ne change plus.
     * Pour reprendre un traitement, le medecin en cree un nouveau.
     */
    private void verifierChangementStatut(StatutTraitement actuel, StatutTraitement nouveau) {
        if (actuel != StatutTraitement.EN_COURS && nouveau != actuel) {
            throw new RegleMetierException("Le traitement est " + libelle(actuel)
                    + " : il ne peut plus changer de statut. Créez un nouveau traitement.");
        }
    }

    static String libelle(StatutTraitement statut) {
        return statut == StatutTraitement.TERMINE ? "terminé" : statut == StatutTraitement.ANNULE ? "annulé" : "en cours";
    }

    /** Regle metier : la date de fin ne peut pas preceder la date de debut */
    private void verifierDates(Traitement t) {
        if (t.getDateDebut() != null && t.getDateFin() != null && t.getDateFin().isBefore(t.getDateDebut())) {
            throw new RegleMetierException("La date de fin (" + t.getDateFin()
                    + ") est antérieure à la date de début (" + t.getDateDebut() + ")");
        }
    }
}
