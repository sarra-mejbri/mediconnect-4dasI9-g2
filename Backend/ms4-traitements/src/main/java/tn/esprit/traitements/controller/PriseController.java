package tn.esprit.traitements.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.traitements.dto.PriseRequest;
import tn.esprit.traitements.dto.PriseResponse;
import tn.esprit.traitements.entity.Prise;
import tn.esprit.traitements.mapper.TraitementMapper;
import tn.esprit.traitements.security.UtilisateurConnecte;
import tn.esprit.traitements.service.PrescriptionService;
import tn.esprit.traitements.service.PriseService;
import tn.esprit.traitements.service.TraitementService;

import java.net.URI;
import java.util.List;

@Tag(name = "Prises")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PriseController {

    private final PriseService service;
    private final PrescriptionService prescriptionService;
    private final TraitementService traitementService;
    private final UtilisateurConnecte utilisateur;

    @Operation(summary = "Planifier une prise pour une prescription")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping("/prescriptions/{prescriptionId}/intakes")
    public ResponseEntity<PriseResponse> create(@PathVariable Long prescriptionId,
                                                @Valid @RequestBody PriseRequest request) {
        Prise saved = service.create(prescriptionId, TraitementMapper.toEntity(request));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/intakes/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(TraitementMapper.toResponse(saved));
    }

    @Operation(summary = "Lister les prises d'une prescription")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/prescriptions/{prescriptionId}/intakes")
    public List<PriseResponse> findByPrescription(@PathVariable Long prescriptionId) {
        utilisateur.verifierAcces(prescriptionService.findById(prescriptionId).getTraitement().getPatientId());
        return service.findByPrescription(prescriptionId).stream().map(TraitementMapper::toResponse).toList();
    }

    @Operation(summary = "Lister toutes les prises d'un traitement")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/treatments/{traitementId}/intakes")
    public List<PriseResponse> findByTraitement(@PathVariable Long traitementId) {
        utilisateur.verifierAcces(traitementService.findById(traitementId).getPatientId());
        return service.findByTraitement(traitementId).stream().map(TraitementMapper::toResponse).toList();
    }

    @Operation(summary = "Consulter une prise")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/intakes/{id}")
    public PriseResponse findById(@PathVariable Long id) {
        Prise prise = service.findById(id);
        utilisateur.verifierAcces(proprietaire(prise));
        return TraitementMapper.toResponse(prise);
    }

    @Operation(summary = "Modifier une prise (ex. statut CONFIRMEE + datePrise)")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @PutMapping("/intakes/{id}")
    public PriseResponse update(@PathVariable Long id, @Valid @RequestBody PriseRequest request) {
        utilisateur.verifierAcces(proprietaire(service.findById(id)));
        return TraitementMapper.toResponse(service.update(id, TraitementMapper.toEntity(request)));
    }

    @Operation(summary = "Supprimer une prise")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/intakes/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private String proprietaire(Prise prise) {
        return prise.getPrescription().getTraitement().getPatientId();
    }
}
