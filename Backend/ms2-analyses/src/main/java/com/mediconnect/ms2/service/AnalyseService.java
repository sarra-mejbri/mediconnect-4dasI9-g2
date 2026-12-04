package com.mediconnect.ms2.service;

import com.mediconnect.ms2.entity.Analyse;
import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.enums.StatutDemande;
import com.mediconnect.ms2.exception.ConflictException;
import com.mediconnect.ms2.exception.ResourceNotFoundException;
import com.mediconnect.ms2.repository.AnalyseRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalyseService {

    private final AnalyseRepository repository;
    private final DemandeAnalyseService demandeService;

    public AnalyseService(AnalyseRepository repository, DemandeAnalyseService demandeService) {
        this.repository = repository;
        this.demandeService = demandeService;
    }

    public Analyse create(Long demandeId, Analyse analyse) {
        analyse.setId(null);
        analyse.setDemande(demandeService.findById(demandeId)); // 404 si la demande n'existe pas
        return repository.save(analyse);
    }

    public List<Analyse> findByDemande(Long demandeId) {
        demandeService.findById(demandeId);
        return repository.findByDemande_Id(demandeId);
    }

    public List<Analyse> findAll() {
        return repository.findAll();
    }

    public Analyse findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Analyse " + id + " introuvable"));
    }

    public Analyse update(Long id, Analyse donnees) {
        Analyse existante = findById(id);
        existante.setType(donnees.getType());
        existante.setDescription(donnees.getDescription());
        return repository.save(existante);
    }

    /** Multiplicite 1..* : on ne retire pas la derniere analyse d'une demande deja lancee. */
    public void delete(Long id) {
        Analyse analyse = findById(id);
        DemandeAnalyse demande = analyse.getDemande();
        boolean lancee = demande.getStatut() != StatutDemande.EN_ATTENTE
                && demande.getStatut() != StatutDemande.ANNULEE;
        if (lancee && repository.findByDemande_Id(demande.getId()).size() == 1) {
            throw new ConflictException("Impossible de supprimer la derniere analyse de la demande "
                    + demande.getId() + " (statut " + demande.getStatut() + ")");
        }
        repository.delete(analyse); // son resultat est supprime en cascade
    }
}
