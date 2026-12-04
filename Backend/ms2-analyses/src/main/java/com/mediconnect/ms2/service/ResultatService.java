package com.mediconnect.ms2.service;

import com.mediconnect.ms2.entity.Resultat;
import com.mediconnect.ms2.exception.ConflictException;
import com.mediconnect.ms2.exception.ResourceNotFoundException;
import com.mediconnect.ms2.repository.ResultatRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ResultatService {

    private final ResultatRepository repository;
    private final AnalyseService analyseService;

    public ResultatService(ResultatRepository repository, AnalyseService analyseService) {
        this.repository = repository;
        this.analyseService = analyseService;
    }

    /** Multiplicite 0..1 : une analyse a au plus un resultat, sinon 409. */
    public Resultat create(Long analyseId, Resultat resultat) {
        var analyse = analyseService.findById(analyseId);
        if (repository.existsByAnalyse_Id(analyseId)) {
            throw new ConflictException("L'analyse " + analyseId + " a deja un resultat (utilisez PUT)");
        }
        resultat.setId(null);
        resultat.setAnalyse(analyse);
        if (resultat.getDateResultat() == null) resultat.setDateResultat(LocalDateTime.now());
        return repository.save(resultat);
    }

    public Resultat findByAnalyse(Long analyseId) {
        analyseService.findById(analyseId);
        return repository.findByAnalyse_Id(analyseId)
                .orElseThrow(() -> new ResourceNotFoundException("Pas encore de resultat pour l'analyse " + analyseId));
    }

    public List<Resultat> findAll() {
        return repository.findAll();
    }

    public Resultat update(Long analyseId, Resultat donnees) {
        Resultat existant = findByAnalyse(analyseId);
        existant.setValeurs(donnees.getValeurs());
        existant.setUnite(donnees.getUnite());
        existant.setInterpretation(donnees.getInterpretation());
        if (donnees.getDateResultat() != null) existant.setDateResultat(donnees.getDateResultat());
        return repository.save(existant);
    }

    public void delete(Long analyseId) {
        repository.delete(findByAnalyse(analyseId));
    }
}
