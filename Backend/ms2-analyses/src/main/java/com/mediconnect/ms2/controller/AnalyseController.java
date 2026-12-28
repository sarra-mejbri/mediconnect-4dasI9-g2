package com.mediconnect.ms2.controller;

import com.mediconnect.ms2.dto.AnalyseRequest;
import com.mediconnect.ms2.dto.AnalyseResponse;
import com.mediconnect.ms2.entity.Analyse;
import com.mediconnect.ms2.mapper.AnalyseMapper;
import com.mediconnect.ms2.security.UtilisateurConnecte;
import com.mediconnect.ms2.service.AnalyseService;
import com.mediconnect.ms2.service.DemandeAnalyseService;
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
@RequestMapping("/api")
@Tag(name = "Analyses", description = "Analyses d'une demande")
public class AnalyseController {

    private final AnalyseService service;
    private final DemandeAnalyseService demandeService;
    private final UtilisateurConnecte utilisateur;

    public AnalyseController(AnalyseService service, DemandeAnalyseService demandeService,
                             UtilisateurConnecte utilisateur) {
        this.service = service;
        this.demandeService = demandeService;
        this.utilisateur = utilisateur;
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping("/lab-requests/{demandeId}/analyses")
    @Operation(summary = "Ajouter une analyse a une demande")
    @ApiResponse(responseCode = "201", description = "Analyse creee (en-tete Location)")
    @ApiResponse(responseCode = "404", description = "Demande introuvable")
    public ResponseEntity<AnalyseResponse> create(@PathVariable Long demandeId, @Valid @RequestBody AnalyseRequest request) {
        Analyse creee = service.create(demandeId, AnalyseMapper.toEntity(request));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/analyses/{id}").buildAndExpand(creee.getId()).toUri();
        return ResponseEntity.created(location).body(AnalyseMapper.toResponse(creee));
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','LABORANTIN','ADMIN')")
    @GetMapping("/lab-requests/{demandeId}/analyses")
    @Operation(summary = "Lister les analyses d'une demande")
    public List<AnalyseResponse> getByDemande(@PathVariable Long demandeId) {
        utilisateur.verifierAcces(demandeService.findById(demandeId).getPatientId());
        return service.findByDemande(demandeId).stream().map(AnalyseMapper::toResponse).toList();
    }

    @PreAuthorize("hasAnyRole('MEDECIN','LABORANTIN','ADMIN')")
    @GetMapping("/analyses")
    @Operation(summary = "Lister toutes les analyses")
    public List<AnalyseResponse> getAll() {
        return service.findAll().stream().map(AnalyseMapper::toResponse).toList();
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','LABORANTIN','ADMIN')")
    @GetMapping("/analyses/{id}")
    @Operation(summary = "Afficher une analyse")
    @ApiResponse(responseCode = "404", description = "Analyse introuvable")
    public AnalyseResponse getById(@PathVariable Long id) {
        Analyse analyse = service.findById(id);
        utilisateur.verifierAcces(analyse.getDemande().getPatientId());
        return AnalyseMapper.toResponse(analyse);
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/analyses/{id}")
    @Operation(summary = "Modifier une analyse")
    public AnalyseResponse update(@PathVariable Long id, @Valid @RequestBody AnalyseRequest request) {
        return AnalyseMapper.toResponse(service.update(id, AnalyseMapper.toEntity(request)));
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/analyses/{id}")
    @Operation(summary = "Supprimer une analyse (et son resultat)")
    @ApiResponse(responseCode = "204", description = "Analyse supprimee")
    @ApiResponse(responseCode = "409", description = "Derniere analyse d'une demande deja lancee")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
