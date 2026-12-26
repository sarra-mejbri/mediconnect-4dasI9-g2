package tn.esprit.traitements.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.traitements.dto.TraitementRequest;
import tn.esprit.traitements.dto.TraitementResponse;
import tn.esprit.traitements.entity.Traitement;
import tn.esprit.traitements.mapper.TraitementMapper;
import tn.esprit.traitements.security.UtilisateurConnecte;
import tn.esprit.traitements.service.TraitementService;

import java.net.URI;
import java.util.List;

@Tag(name = "Traitements")
@RestController
@RequestMapping("/api/treatments")
@RequiredArgsConstructor
public class TraitementController {

    private final TraitementService service;
    private final UtilisateurConnecte utilisateur;

    @Operation(summary = "Créer un traitement")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping
    public ResponseEntity<TraitementResponse> create(@Valid @RequestBody TraitementRequest request) {
        Traitement saved = service.create(TraitementMapper.toEntity(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(TraitementMapper.toResponse(saved));
    }

    @Operation(summary = "Lister les traitements (filtre optionnel par patient)")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping
    public List<TraitementResponse> findAll(@RequestParam(required = false) String patientId) {
        // Un patient ne voit que ses propres traitements
        if (utilisateur.estPatient()) patientId = utilisateur.patientId();
        return service.findAll(patientId).stream().map(TraitementMapper::toResponse).toList();
    }

    @Operation(summary = "Consulter un traitement")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/{id}")
    public TraitementResponse findById(@PathVariable Long id) {
        Traitement t = service.findById(id);
        utilisateur.verifierAcces(t.getPatientId());
        return TraitementMapper.toResponse(t);
    }

    @Operation(summary = "Modifier un traitement")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/{id}")
    public TraitementResponse update(@PathVariable Long id, @Valid @RequestBody TraitementRequest request) {
        return TraitementMapper.toResponse(service.update(id, TraitementMapper.toEntity(request)));
    }

    @Operation(summary = "Supprimer un traitement (et ses prescriptions / prises)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
