package com.mediconnect.ms2.service;

import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.enums.Priorite;
import com.mediconnect.ms2.enums.StatutDemande;
import com.mediconnect.ms2.exception.ConflictException;
import com.mediconnect.ms2.exception.ResourceNotFoundException;
import com.mediconnect.ms2.repository.AnalyseRepository;
import com.mediconnect.ms2.repository.DemandeAnalyseRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DemandeAnalyseService {

    private final DemandeAnalyseRepository repository;
    private final AnalyseRepository analyseRepository;
    private final LaboratoireService laboratoireService;
    private final HospitalisationService hospitalisationService;

    public DemandeAnalyseService(DemandeAnalyseRepository repository,
                                 AnalyseRepository analyseRepository,
                                 LaboratoireService laboratoireService,
                                 HospitalisationService hospitalisationService) {
        this.repository = repository;
        this.analyseRepository = analyseRepository;
        this.laboratoireService = laboratoireService;
        this.hospitalisationService = hospitalisationService;
    }

    public DemandeAnalyse create(Long laboratoireId, DemandeAnalyse demande) {
        demande.setId(null);
        demande.setLaboratoire(laboratoireService.findById(laboratoireId)); // 404 si le labo n'existe pas
        demande.setPriorite(calculerPriorite(demande));
        demande.setStatut(StatutDemande.EN_ATTENTE); // une nouvelle demande commence toujours en attente
        return repository.save(demande);
    }

    /** URGENTE si le medecin l'a choisi ou si le patient est hospitalise (MS6), sinon NORMALE. */
    private Priorite calculerPriorite(DemandeAnalyse demande) {
        if (demande.getPriorite() == Priorite.URGENTE) return Priorite.URGENTE;
        return hospitalisationService.estHospitalise(demande.getPatientId()) ? Priorite.URGENTE : Priorite.NORMALE;
    }

    public List<DemandeAnalyse> findAll(String patientId, StatutDemande statut) {
        boolean parPatient = patientId != null && !patientId.isBlank();
        if (parPatient && statut != null) return repository.findByPatientIdAndStatut(patientId.trim(), statut);
        if (parPatient) return repository.findByPatientId(patientId.trim());
        if (statut != null) return repository.findByStatut(statut);
        return repository.findAll();
    }

    public List<DemandeAnalyse> findByLaboratoire(Long laboratoireId) {
        laboratoireService.findById(laboratoireId);
        return repository.findByLaboratoire_Id(laboratoireId);
    }

    public DemandeAnalyse findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande d'analyse " + id + " introuvable"));
    }

    public DemandeAnalyse update(Long id, DemandeAnalyse donnees) {
        DemandeAnalyse existante = findById(id);
        existante.setPatientId(donnees.getPatientId());
        existante.setMedecinId(donnees.getMedecinId());
        existante.setDatePrelevement(donnees.getDatePrelevement());
        if (donnees.getPriorite() != null) existante.setPriorite(donnees.getPriorite());
        if (donnees.getStatut() != null) {
            verifierAuMoinsUneAnalyse(existante, donnees.getStatut());
            existante.setStatut(donnees.getStatut());
        }
        return repository.save(existante);
    }

    /** Multiplicite 1..* : une demande ne peut avancer (PRELEVEE, EN_COURS, TERMINEE) sans au moins une analyse. */
    private void verifierAuMoinsUneAnalyse(DemandeAnalyse demande, StatutDemande nouveau) {
        boolean avance = nouveau != StatutDemande.EN_ATTENTE && nouveau != StatutDemande.ANNULEE;
        if (avance && analyseRepository.findByDemande_Id(demande.getId()).isEmpty()) {
            throw new ConflictException("La demande " + demande.getId()
                    + " doit contenir au moins une analyse avant de passer a " + nouveau);
        }
    }

    public void delete(Long id) {
        repository.delete(findById(id)); // ses analyses et resultats sont supprimes en cascade
    }
}
