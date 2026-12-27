package tn.esprit.traitements.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.traitements.dto.PrescriptionRequest;
import tn.esprit.traitements.dto.PrescriptionResponse;
import tn.esprit.traitements.entity.Prescription;
import tn.esprit.traitements.mapper.TraitementMapper;
import tn.esprit.traitements.security.UtilisateurConnecte;
import tn.esprit.traitements.service.PrescriptionService;
import tn.esprit.traitements.service.TraitementService;

import java.net.URI;
import java.util.List;

@Tag(name = "Prescriptions")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PrescriptionController {

    private final PrescriptionService service;
    private final TraitementService traitementService;
    private final UtilisateurConnecte utilisateur;

    @Operation(summary = "Ajouter une prescription à un traitement (les prises sont générées automatiquement)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping("/treatments/{traitementId}/prescriptions")
    public ResponseEntity<PrescriptionResponse> create(@PathVariable Long traitementId,
                                                       @Valid @RequestBody PrescriptionRequest request) {
        Prescription saved = service.create(traitementId, TraitementMapper.toEntity(request));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/prescriptions/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(TraitementMapper.toResponse(saved));
    }

    @Operation(summary = "Lister les prescriptions d'un traitement")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','ADMIN')")
    @GetMapping("/treatments/{traitementId}/prescriptions")
    public List<PrescriptionResponse> findByTraitement(@PathVariable Long traitementId) {
        utilisateur.verifierAcces(traitementService.findById(traitementId).getPatientId());
        return service.findByTraitement(traitementId).stream().map(TraitementMapper::toResponse).toList();
    }

    @Operation(summary = "Lister toutes les prescriptions")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','ADMIN')")
    @GetMapping("/prescriptions")
    public List<PrescriptionResponse> findAll() {
        return service.findAll().stream()
                // Un patient ne voit que ses propres prescriptions
                .filter(p -> !utilisateur.estPatient()
                        || p.getTraitement().getPatientId().equals(utilisateur.patientId()))
                .map(TraitementMapper::toResponse)
                .toList();
    }

    @Operation(summary = "Consulter une prescription")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','ADMIN')")
    @GetMapping("/prescriptions/{id}")
    public PrescriptionResponse findById(@PathVariable Long id) {
        Prescription p = service.findById(id);
        utilisateur.verifierAcces(p.getTraitement().getPatientId());
        return TraitementMapper.toResponse(p);
    }

    @Operation(summary = "Modifier une prescription")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/prescriptions/{id}")
    public PrescriptionResponse update(@PathVariable Long id, @Valid @RequestBody PrescriptionRequest request) {
        return TraitementMapper.toResponse(service.update(id, TraitementMapper.toEntity(request)));
    }

    @Operation(summary = "Supprimer une prescription (et ses prises)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/prescriptions/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
