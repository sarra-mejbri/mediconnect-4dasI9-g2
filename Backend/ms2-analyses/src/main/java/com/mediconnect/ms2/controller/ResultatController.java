package com.mediconnect.ms2.controller;

import com.mediconnect.ms2.dto.ResultatRequest;
import com.mediconnect.ms2.dto.ResultatResponse;
import com.mediconnect.ms2.entity.Resultat;
import com.mediconnect.ms2.mapper.AnalyseMapper;
import com.mediconnect.ms2.producer.ResultatProducer;
import com.mediconnect.ms2.security.UtilisateurConnecte;
import com.mediconnect.ms2.service.AnalyseService;
import com.mediconnect.ms2.service.ResultatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/analyses")
@Tag(name = "Resultats", description = "Resultat d'une analyse (0 ou 1 par analyse)")
public class ResultatController {

    private final ResultatService service;
    private final AnalyseService analyseService;
    private final ResultatProducer producer;
    private final UtilisateurConnecte utilisateur;

    public ResultatController(ResultatService service, AnalyseService analyseService,
                              ResultatProducer producer, UtilisateurConnecte utilisateur) {
        this.service = service;
        this.analyseService = analyseService;
        this.producer = producer;
        this.utilisateur = utilisateur;
    }

    @PreAuthorize("hasAnyRole('LABORANTIN','ADMIN')")
    @PostMapping("/{analyseId}/result")
    @Operation(summary = "Saisir le resultat d'une analyse")
    @ApiResponse(responseCode = "201", description = "Resultat cree (en-tete Location)")
    @ApiResponse(responseCode = "409", description = "L'analyse a deja un resultat")
    public ResponseEntity<ResultatResponse> create(@PathVariable Long analyseId, @Valid @RequestBody ResultatRequest request) {
        Resultat cree = service.create(analyseId, AnalyseMapper.toEntity(request));
        producer.envoyerResultatDisponible(cree); // previent MS3, MS4, MS6 et MS7
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(AnalyseMapper.toResponse(cree));
    }

    @PreAuthorize("hasAnyRole('MEDECIN','LABORANTIN','ADMIN')")
    @GetMapping("/results")
    @Operation(summary = "Lister tous les resultats")
    public List<ResultatResponse> getAll() {
        return service.findAll().stream().map(AnalyseMapper::toResponse).toList();
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','LABORANTIN','ADMIN')")
    @GetMapping("/{analyseId}/result")
    @Operation(summary = "Afficher le resultat d'une analyse")
    @ApiResponse(responseCode = "404", description = "Analyse introuvable ou pas encore de resultat")
    public ResultatResponse get(@PathVariable Long analyseId) {
        utilisateur.verifierAcces(analyseService.findById(analyseId).getDemande().getPatientId());
        return AnalyseMapper.toResponse(service.findByAnalyse(analyseId));
    }

    @PreAuthorize("hasAnyRole('LABORANTIN','ADMIN')")
    @PutMapping("/{analyseId}/result")
    @Operation(summary = "Modifier le resultat d'une analyse")
    public ResultatResponse update(@PathVariable Long analyseId, @Valid @RequestBody ResultatRequest request) {
        return AnalyseMapper.toResponse(service.update(analyseId, AnalyseMapper.toEntity(request)));
    }

    @PreAuthorize("hasAnyRole('LABORANTIN','ADMIN')")
    @DeleteMapping("/{analyseId}/result")
    @Operation(summary = "Supprimer le resultat d'une analyse")
    @ApiResponse(responseCode = "204", description = "Resultat supprime")
    public ResponseEntity<Void> delete(@PathVariable Long analyseId) {
        service.delete(analyseId);
        return ResponseEntity.noContent().build();
    }
}
