package com.mediconnect.ms2.controller;

import com.mediconnect.ms2.entity.Analyse;
import com.mediconnect.ms2.service.AnalyseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Analyses", description = "Analyses d'une demande")
public class AnalyseController {

    private final AnalyseService service;

    public AnalyseController(AnalyseService service) {
        this.service = service;
    }

    @PostMapping("/lab-requests/{demandeId}/analyses")
    @Operation(summary = "Ajouter une analyse a une demande")
    @ApiResponse(responseCode = "201", description = "Analyse creee (en-tete Location)")
    @ApiResponse(responseCode = "404", description = "Demande introuvable")
    public ResponseEntity<Analyse> create(@PathVariable Long demandeId, @Valid @RequestBody Analyse analyse) {
        Analyse creee = service.create(demandeId, analyse);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/analyses/{id}").buildAndExpand(creee.getId()).toUri();
        return ResponseEntity.created(location).body(creee);
    }

    @GetMapping("/lab-requests/{demandeId}/analyses")
    @Operation(summary = "Lister les analyses d'une demande")
    public List<Analyse> getByDemande(@PathVariable Long demandeId) {
        return service.findByDemande(demandeId);
    }

    @GetMapping("/analyses")
    @Operation(summary = "Lister toutes les analyses")
    public List<Analyse> getAll() {
        return service.findAll();
    }

    @GetMapping("/analyses/{id}")
    @Operation(summary = "Afficher une analyse")
    @ApiResponse(responseCode = "404", description = "Analyse introuvable")
    public Analyse getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/analyses/{id}")
    @Operation(summary = "Modifier une analyse")
    public Analyse update(@PathVariable Long id, @Valid @RequestBody Analyse analyse) {
        return service.update(id, analyse);
    }

    @DeleteMapping("/analyses/{id}")
    @Operation(summary = "Supprimer une analyse (et son resultat)")
    @ApiResponse(responseCode = "204", description = "Analyse supprimee")
    @ApiResponse(responseCode = "409", description = "Derniere analyse d'une demande deja lancee")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
