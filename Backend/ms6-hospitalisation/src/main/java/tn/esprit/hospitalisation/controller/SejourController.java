package tn.esprit.hospitalisation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.hospitalisation.dto.SejourRequest;
import tn.esprit.hospitalisation.entity.Sejour;
import tn.esprit.hospitalisation.security.UtilisateurConnecte;
import tn.esprit.hospitalisation.service.AdmissionService;
import tn.esprit.hospitalisation.service.SejourService;

import java.net.URI;
import java.util.List;

@Tag(name = "Séjours")
@RestController
@RequestMapping("/api/admissions/{admissionId}/stays")
@RequiredArgsConstructor
public class SejourController {

    private final SejourService service;
    private final AdmissionService admissionService;
    private final UtilisateurConnecte utilisateur;

    @Operation(summary = "Attribuer une chambre libre (409 si la chambre est occupée)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping
    public ResponseEntity<Sejour> create(@PathVariable Long admissionId, @Valid @RequestBody SejourRequest request) {
        Sejour saved = service.create(admissionId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Lister les séjours d'une admission")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping
    public List<Sejour> findAll(@PathVariable Long admissionId) {
        utilisateur.verifierAcces(admissionService.findById(admissionId).getPatientId());
        return service.findByAdmission(admissionId);
    }

    @Operation(summary = "Consulter un séjour")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping("/{id}")
    public Sejour findById(@PathVariable Long admissionId, @PathVariable Long id) {
        utilisateur.verifierAcces(admissionService.findById(admissionId).getPatientId());
        return service.findById(admissionId, id);
    }

    @Operation(summary = "Modifier un séjour (dates, statut)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/{id}")
    public Sejour update(@PathVariable Long admissionId, @PathVariable Long id, @RequestBody Sejour s) {
        return service.update(admissionId, id, s);
    }

    @Operation(summary = "Supprimer un séjour")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long admissionId, @PathVariable Long id) {
        service.delete(admissionId, id);
        return ResponseEntity.noContent().build();
    }
}
