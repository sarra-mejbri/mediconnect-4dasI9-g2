package tn.esprit.traitements.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.traitements.client.MedicamentClient;
import tn.esprit.traitements.entity.Prescription;
import tn.esprit.traitements.entity.Traitement;
import tn.esprit.traitements.exception.ResourceNotFoundException;
import tn.esprit.traitements.repository.PrescriptionRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PrescriptionService {

    private final PrescriptionRepository repository;
    private final TraitementService traitementService;
    private final MedicamentClient medicamentClient;

    public Prescription create(Long traitementId, Prescription p) {
        Traitement t = traitementService.findById(traitementId);
        p.setId(null);
        p.setTraitement(t);
        return ajouterMedicament(repository.save(p));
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