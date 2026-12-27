package com.mediconnect.ms2.controller;

import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.enums.StatutDemande;
import com.mediconnect.ms2.service.DemandeAnalyseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
@Tag(name = "Demandes d'analyse", description = "Demandes d'analyse d'un patient dans un laboratoire")
public class DemandeAnalyseController {

    private final DemandeAnalyseService service;

    public DemandeAnalyseController(DemandeAnalyseService service) {
        this.service = service;
    }

    @PostMapping("/lab-requests")
    @Operation(summary = "Creer une demande d'analyse dans un laboratoire (statut EN_ATTENTE)")
    @ApiResponse(responseCode = "201", description = "Demande creee (en-tete Location)")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "404", description = "Laboratoire introuvable")
    public ResponseEntity<DemandeAnalyse> create(
            @Parameter(description = "Id du laboratoire", example = "1") @RequestParam Long laboratoireId,
            @Valid @RequestBody DemandeAnalyse demande) {
        DemandeAnalyse creee = service.create(laboratoireId, demande);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/lab-requests/{id}").buildAndExpand(creee.getId()).toUri();
        return ResponseEntity.created(location).body(creee);
    }

    @GetMapping("/lab-requests")
    @Operation(summary = "Lister les demandes (filtres optionnels : patient, statut)")
    public List<DemandeAnalyse> getAll(
            @Parameter(description = "Patient, ex : P001") @RequestParam(required = false) String patientId,
            @Parameter(description = "Statut, ex : EN_ATTENTE") @RequestParam(required = false) StatutDemande statut) {
        return service.findAll(patientId, statut);
    }

    @GetMapping("/labs/{laboratoireId}/lab-requests")
    @Operation(summary = "Lister les demandes d'un laboratoire")
    @ApiResponse(responseCode = "404", description = "Laboratoire introuvable")
    public List<DemandeAnalyse> getByLaboratoire(@PathVariable Long laboratoireId) {
        return service.findByLaboratoire(laboratoireId);
    }

    @GetMapping("/lab-requests/{id}")
    @Operation(summary = "Afficher une demande")
    @ApiResponse(responseCode = "404", description = "Demande introuvable")
    public DemandeAnalyse getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/lab-requests/{id}")
    @Operation(summary = "Modifier une demande (dont son statut)")
    @ApiResponse(responseCode = "200", description = "Demande modifiee")
    @ApiResponse(responseCode = "409", description = "Statut impossible : la demande n'a aucune analyse")
    public DemandeAnalyse update(@PathVariable Long id, @Valid @RequestBody DemandeAnalyse demande) {
        return service.update(id, demande);
    }

    @DeleteMapping("/lab-requests/{id}")
    @Operation(summary = "Supprimer une demande (et ses analyses / resultats)")
    @ApiResponse(responseCode = "204", description = "Demande supprimee")
    @ApiResponse(responseCode = "404", description = "Demande introuvable")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
