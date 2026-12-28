package tn.esprit.traitements.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.traitements.entity.Prescription;
import tn.esprit.traitements.entity.Prise;
import tn.esprit.traitements.enums.StatutPrise;
import tn.esprit.traitements.enums.StatutTraitement;
import tn.esprit.traitements.exception.RegleMetierException;
import tn.esprit.traitements.exception.ResourceNotFoundException;
import tn.esprit.traitements.producer.PriseProducer;
import tn.esprit.traitements.repository.PriseRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PriseService {

    private final PriseRepository repository;
    private final PrescriptionService prescriptionService;
    private final TraitementService traitementService;
    private final PriseProducer priseProducer;

    /** Une prise peut etre confirmee au plus tot 1 h avant l'heure prevue (le rappel part 30 min avant) */
    static final int AVANCE_CONFIRMATION_HEURES = 1;

    public Prise create(Long prescriptionId, Prise p) {
        Prescription prescription = prescriptionService.findById(prescriptionId);
        p.setId(null);
        p.setPrescription(prescription);
        verifierTraitementEnCours(p);
        if (p.getStatut() == null) p.setStatut(StatutPrise.PREVUE);
        Prise saved = repository.save(p);
        publierSiNecessaire(null, saved);
        return saved;
    }

    public List<Prise> findByPrescription(Long prescriptionId) {
        prescriptionService.findById(prescriptionId);
        return repository.findByPrescription_Id(prescriptionId);
    }

    public List<Prise> findByTraitement(Long traitementId) {
        traitementService.findById(traitementId);
        return repository.findByPrescription_Traitement_Id(traitementId);
    }

    public Prise findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Prise", id));
    }

    public Prise update(Long id, Prise data) {
        Prise p = findById(id);
        StatutPrise ancienStatut = p.getStatut();
        LocalDateTime heurePrevue = p.getDatePrevue(); // heure enregistree (on ne contourne pas la regle B en la changeant)
        verifierTraitementEnCours(p);
        p.setDatePrevue(data.getDatePrevue());
        p.setDatePrise(data.getDatePrise());
        if (data.getStatut() != null) {
            verifierChangementStatut(ancienStatut, data.getStatut(), heurePrevue);
            p.setStatut(data.getStatut());
        }
        Prise saved = repository.save(p);
        publierSiNecessaire(ancienStatut, saved);
        return saved;
    }

    /** Regle metier (C) : les prises d'un traitement TERMINE ou ANNULE sont figees */
    private void verifierTraitementEnCours(Prise p) {
        StatutTraitement statut = p.getPrescription().getTraitement().getStatut();
        if (statut != StatutTraitement.EN_COURS) {
            throw new RegleMetierException("Le traitement est " + TraitementService.libelle(statut)
                    + " : ses prises ne peuvent plus être modifiées.");
        }
    }

    /**
     * Regles metier sur le statut d'une prise :
     * (D) une prise CONFIRMEE est definitive (sinon MS7 la compterait deux fois : prise puis oubliee) ;
     * (B) on ne confirme pas une prise prevue plus tard (au plus tot 1 h avant l'heure prevue).
     */
    private void verifierChangementStatut(StatutPrise ancien, StatutPrise nouveau, LocalDateTime datePrevue) {
        if (ancien == StatutPrise.CONFIRMEE && nouveau != StatutPrise.CONFIRMEE) {
            throw new RegleMetierException("Cette prise est déjà confirmée : elle ne peut plus changer de statut.");
        }
        if (nouveau == StatutPrise.CONFIRMEE && ancien != StatutPrise.CONFIRMEE && datePrevue != null
                && datePrevue.isAfter(LocalDateTime.now().plusHours(AVANCE_CONFIRMATION_HEURES))) {
            throw new RegleMetierException("Impossible de confirmer une prise prévue le " + datePrevue.toLocalDate()
                    + " à " + datePrevue.toLocalTime() + " : elle n'a pas encore eu lieu.");
        }
    }

    /** Communication asynchrone : on previent MS7 quand une prise devient CONFIRMEE ou OUBLIEE. */
    private void publierSiNecessaire(StatutPrise ancienStatut, Prise prise) {
        if (prise.getStatut() == ancienStatut) return; // pas de changement de statut
        if (prise.getStatut() == StatutPrise.CONFIRMEE) {
            priseProducer.envoyerPriseConfirmee(prise);
        } else if (prise.getStatut() == StatutPrise.OUBLIEE) {
            priseProducer.envoyerPriseOubliee(prise);
        }
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }
}
