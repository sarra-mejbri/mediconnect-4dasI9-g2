package tn.esprit.traitements.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.traitements.entity.Prescription;
import tn.esprit.traitements.service.PrescriptionService;
import tn.esprit.traitements.service.TraitementService;
import tn.esprit.traitements.security.UtilisateurConnecte;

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

    @Operation(summary = "Ajouter une prescription à un traitement")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping("/treatments/{traitementId}/prescriptions")
    public ResponseEntity<Prescription> create(@PathVariable Long traitementId,
                                               @Valid @RequestBody Prescription p) {
        Prescription saved = service.create(traitementId, p);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/prescriptions/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Lister les prescriptions d'un traitement")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','ADMIN')")
    @GetMapping("/treatments/{traitementId}/prescriptions")
    public List<Prescription> findByTraitement(@PathVariable Long traitementId) {
        utilisateur.verifierAcces(traitementService.findById(traitementId).getPatientId());
        return service.findByTraitement(traitementId);
    }

    @Operation(summary = "Lister toutes les prescriptions")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','ADMIN')")
    @GetMapping("/prescriptions")
    public List<Prescription> findAll() {
        List<Prescription> toutes = service.findAll();
        if (!utilisateur.estPatient()) return toutes;
        return toutes.stream()
                .filter(p -> p.getTraitement().getPatientId().equals(utilisateur.patientId()))
                .toList();
    }

    @Operation(summary = "Consulter une prescription")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','ADMIN')")
    @GetMapping("/prescriptions/{id}")
    public Prescription findById(@PathVariable Long id) {
        Prescription p = service.findById(id);
        utilisateur.verifierAcces(p.getTraitement().getPatientId());
        return p;
    }

    @Operation(summary = "Modifier une prescription")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/prescriptions/{id}")
    public Prescription update(@PathVariable Long id, @Valid @RequestBody Prescription p) {
        return service.update(id, p);
    }

    @Operation(summary = "Supprimer une prescription (et ses prises)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/prescriptions/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}