package tn.esprit.traitements.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.traitements.entity.Traitement;
import tn.esprit.traitements.service.TraitementService;
import tn.esprit.traitements.security.UtilisateurConnecte;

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
    public ResponseEntity<Traitement> create(@Valid @RequestBody Traitement t) {
        Traitement saved = service.create(t);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Lister les traitements (filtre optionnel par patient)")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping
    public List<Traitement> findAll(@RequestParam(required = false) String patientId) {
        // Un patient ne voit que ses propres traitements
        if (utilisateur.estPatient()) patientId = utilisateur.patientId();
        return service.findAll(patientId);
    }

    @Operation(summary = "Consulter un traitement")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/{id}")
    public Traitement findById(@PathVariable Long id) {
        Traitement t = service.findById(id);
        utilisateur.verifierAcces(t.getPatientId());
        return t;
    }

    @Operation(summary = "Modifier un traitement")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/{id}")
    public Traitement update(@PathVariable Long id, @Valid @RequestBody Traitement t) {
        return service.update(id, t);
    }

    @Operation(summary = "Supprimer un traitement (et ses prescriptions / prises)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}