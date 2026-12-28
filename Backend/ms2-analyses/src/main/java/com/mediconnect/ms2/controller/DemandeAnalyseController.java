package com.mediconnect.ms2.controller;

import com.mediconnect.ms2.dto.DemandeAnalyseRequest;
import com.mediconnect.ms2.dto.DemandeAnalyseResponse;
import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.enums.StatutDemande;
import com.mediconnect.ms2.mapper.AnalyseMapper;
import com.mediconnect.ms2.security.UtilisateurConnecte;
import com.mediconnect.ms2.service.DemandeAnalyseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
@Tag(name = "Demandes d'analyse", description = "Demandes d'analyse d'un patient dans un laboratoire")
public class DemandeAnalyseController {

    private final DemandeAnalyseService service;
    private final UtilisateurConnecte utilisateur;

    public DemandeAnalyseController(DemandeAnalyseService service, UtilisateurConnecte utilisateur) {
        this.service = service;
        this.utilisateur = utilisateur;
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping("/lab-requests")
    @Operation(summary = "Creer une demande d'analyse dans un laboratoire (statut EN_ATTENTE)")
    @ApiResponse(responseCode = "201", description = "Demande creee (en-tete Location)")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "404", description = "Laboratoire introuvable")
    public ResponseEntity<DemandeAnalyseResponse> create(
            @Parameter(description = "Id du laboratoire", example = "1") @RequestParam Long laboratoireId,
            @Valid @RequestBody DemandeAnalyseRequest request) {
        DemandeAnalyse creee = service.create(laboratoireId, AnalyseMapper.toEntity(request));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/lab-requests/{id}").buildAndExpand(creee.getId()).toUri();
        return ResponseEntity.created(location).body(AnalyseMapper.toResponse(creee));
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','LABORANTIN','ADMIN')")
    @GetMapping("/lab-requests")
    @Operation(summary = "Lister les demandes (filtres optionnels : patient, statut)")
    public List<DemandeAnalyseResponse> getAll(
            @Parameter(description = "Patient, ex : P001") @RequestParam(required = false) String patientId,
            @Parameter(description = "Statut, ex : EN_ATTENTE") @RequestParam(required = false) StatutDemande statut) {
        // Un patient ne voit que ses propres demandes
        if (utilisateur.estPatient()) {
            utilisateur.exigerCodePatient();
            patientId = utilisateur.patientId();
        }
        return service.findAll(patientId, statut).stream().map(AnalyseMapper::toResponse).toList();
    }

    @PreAuthorize("hasAnyRole('MEDECIN','LABORANTIN','ADMIN')")
    @GetMapping("/labs/{laboratoireId}/lab-requests")
    @Operation(summary = "Lister les demandes d'un laboratoire")
    @ApiResponse(responseCode = "404", description = "Laboratoire introuvable")
    public List<DemandeAnalyseResponse> getByLaboratoire(@PathVariable Long laboratoireId) {
        return service.findByLaboratoire(laboratoireId).stream().map(AnalyseMapper::toResponse).toList();
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','LABORANTIN','ADMIN')")
    @GetMapping("/lab-requests/{id}")
    @Operation(summary = "Afficher une demande")
    @ApiResponse(responseCode = "404", description = "Demande introuvable")
    public DemandeAnalyseResponse getById(@PathVariable Long id) {
        DemandeAnalyse demande = service.findById(id);
        utilisateur.verifierAcces(demande.getPatientId());
        return AnalyseMapper.toResponse(demande);
    }

    @PreAuthorize("hasAnyRole('MEDECIN','LABORANTIN','ADMIN')")
    @PutMapping("/lab-requests/{id}")
    @Operation(summary = "Modifier une demande (dont son statut)")
    @ApiResponse(responseCode = "200", description = "Demande modifiee")
    @ApiResponse(responseCode = "409", description = "Statut impossible : la demande n'a aucune analyse")
    public DemandeAnalyseResponse update(@PathVariable Long id, @Valid @RequestBody DemandeAnalyseRequest request) {
        return AnalyseMapper.toResponse(service.update(id, AnalyseMapper.toEntity(request)));
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/lab-requests/{id}")
    @Operation(summary = "Supprimer une demande (et ses analyses / resultats)")
    @ApiResponse(responseCode = "204", description = "Demande supprimee")
    @ApiResponse(responseCode = "404", description = "Demande introuvable")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
