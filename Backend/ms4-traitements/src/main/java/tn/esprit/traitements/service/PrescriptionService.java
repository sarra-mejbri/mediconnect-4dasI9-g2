package tn.esprit.traitements.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.traitements.client.MedicamentClient;
import tn.esprit.traitements.entity.Prescription;
import tn.esprit.traitements.entity.Traitement;
import tn.esprit.traitements.exception.RegleMetierException;
import tn.esprit.traitements.exception.ResourceNotFoundException;
import tn.esprit.traitements.repository.PrescriptionRepository;

import tn.esprit.traitements.entity.Prise;
import tn.esprit.traitements.enums.StatutPrise;
import tn.esprit.traitements.enums.StatutTraitement;
import tn.esprit.traitements.producer.PrescriptionProducer;
import tn.esprit.traitements.repository.PriseRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PrescriptionService {

    private final PrescriptionRepository repository;
    private final TraitementService traitementService;
    private final MedicamentClient medicamentClient;
    private final PriseRepository priseRepository;
    private final PrescriptionProducer prescriptionProducer;

    /** Nombre maximum de jours de prises generees d'un coup */
    private static final int JOURS_MAX = 30;

    public Prescription create(Long traitementId, Prescription p) {
        Traitement t = traitementService.findById(traitementId);
        // Regle metier : on ne prescrit que dans un traitement en cours
        if (t.getStatut() != StatutTraitement.EN_COURS) {
            throw new RegleMetierException("Impossible d'ajouter une prescription : le traitement "
                    + t.getId() + " est " + t.getStatut());
        }
        p.setId(null);
        p.setTraitement(t);
        Prescription saved = repository.save(p);
        genererPrises(saved);
        prescriptionProducer.envoyerPrescriptionCreee(saved); // -> MS1 verifie le stock du medicament
        return ajouterMedicament(saved);
    }

    public List<Prescription> findByTraitement(Long traitementId) {
        traitementService.findById(traitementId); // 404 si le traitement n'existe pas
        List<Prescription> list = repository.findByTraitement_Id(traitementId);
        list.forEach(this::ajouterMedicament);
        return list;
    }

    public List<Prescription> findAll() {
        List<Prescription> list = repository.findAll();
        list.forEach(this::ajouterMedicament);
        return list;
    }

    public Prescription findById(Long id) {
        return ajouterMedicament(trouver(id));
    }

    public Prescription update(Long id, Prescription data) {
        Prescription p = trouver(id);
        p.setMedicamentId(data.getMedicamentId());
        p.setPosologie(data.getPosologie());
        p.setFrequenceParJour(data.getFrequenceParJour());
        p.setHeuresPrise(data.getHeuresPrise());
        return ajouterMedicament(repository.save(p));
    }

    public void delete(Long id) {
        repository.delete(trouver(id));
    }

    /**
     * Cree automatiquement les prises PREVUE de la prescription :
     * chaque jour du traitement (a partir d'aujourd'hui), a chaque heure de heuresPrise.
     * Sans date de fin : 7 jours. Au maximum JOURS_MAX jours.
     */
    private void genererPrises(Prescription p) {
        Traitement t = p.getTraitement();
        if (t.getStatut() != StatutTraitement.EN_COURS) return;

        LocalDate aujourdhui = LocalDate.now();
        LocalDate debut = t.getDateDebut().isBefore(aujourdhui) ? aujourdhui : t.getDateDebut();
        LocalDate fin = t.getDateFin() != null ? t.getDateFin() : debut.plusDays(6);
        if (fin.isAfter(debut.plusDays(JOURS_MAX - 1))) fin = debut.plusDays(JOURS_MAX - 1);

        List<LocalTime> heures = lireHeures(p);
        LocalDateTime maintenant = LocalDateTime.now();
        List<Prise> prises = new ArrayList<>();
        for (LocalDate jour = debut; !jour.isAfter(fin); jour = jour.plusDays(1)) {
            for (LocalTime heure : heures) {
                LocalDateTime datePrevue = jour.atTime(heure);
                if (datePrevue.isAfter(maintenant)) {
                    prises.add(Prise.builder()
                            .datePrevue(datePrevue)
                            .statut(StatutPrise.PREVUE)
                            .prescription(p)
                            .build());
                }
            }
        }
        priseRepository.saveAll(prises);
        System.out.println(prises.size() + " prises generees pour la prescription " + p.getId());
    }

    /** "08:00,20:00" -> [08:00, 20:00]. Sans heures valides : reparties entre 8h et 20h selon frequenceParJour. */
    private List<LocalTime> lireHeures(Prescription p) {
        List<LocalTime> heures = new ArrayList<>();
        if (p.getHeuresPrise() != null) {
            for (String h : p.getHeuresPrise().split(",")) {
                String texte = h.trim();
                if (texte.length() == 4) texte = "0" + texte; // 8:00 -> 08:00
                try {
                    heures.add(LocalTime.parse(texte));
                } catch (DateTimeParseException e) {
                    System.out.println("Heure ignoree : " + h);
                }
            }
        }
        if (heures.isEmpty()) {
            int n = Math.max(1, p.getFrequenceParJour());
            for (int i = 0; i < n; i++) {
                heures.add(LocalTime.of(n == 1 ? 8 : 8 + (12 * i) / (n - 1), 0));
            }
        }
        return heures;
    }

    private Prescription trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Prescription", id));
    }

    /**
     * Communication synchrone MS4 -> MS1 : nom et dosage du medicament.
     * Si MS1 est arrete (ou le medicament introuvable), on garde la prescription avec medicamentId seul.
     */
    private Prescription ajouterMedicament(Prescription p) {
        try {
            p.setMedicament(medicamentClient.findById(p.getMedicamentId()));
        } catch (Exception e) {
            System.out.println("MS1 indisponible : prescription " + p.getId() + " affichee avec medicamentId seul");
            p.setMedicament(null);
        }
        return p;
    }
}