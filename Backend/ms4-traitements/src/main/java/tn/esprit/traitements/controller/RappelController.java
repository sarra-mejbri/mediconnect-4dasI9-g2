package tn.esprit.traitements.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.traitements.entity.Rappel;
import tn.esprit.traitements.service.RappelService;
import tn.esprit.traitements.security.UtilisateurConnecte;

import java.net.URI;
import java.util.List;

@Tag(name = "Rappels")
@RestController
@RequestMapping("/api/reminders")
@RequiredArgsConstructor
public class RappelController {

    private final RappelService service;
    private final UtilisateurConnecte utilisateur;

    @Operation(summary = "Créer un rappel (priseId optionnel)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping
    public ResponseEntity<Rappel> create(@Valid @RequestBody Rappel r,
                                         @RequestParam(required = false) Long priseId) {
        Rappel saved = service.create(r, priseId);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().replaceQuery(null)
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Lister les rappels (filtre optionnel par patient)")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping
    public List<Rappel> findAll(@RequestParam(required = false) String patientId) {
        // Un patient ne voit que ses propres rappels
        if (utilisateur.estPatient()) patientId = utilisateur.patientId();
        return service.findAll(patientId);
    }

    @Operation(summary = "Consulter un rappel")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/{id}")
    public Rappel findById(@PathVariable Long id) {
        Rappel r = service.findById(id);
        utilisateur.verifierAcces(r.getPatientId());
        return r;
    }

    @Operation(summary = "Modifier un rappel")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/{id}")
    public Rappel update(@PathVariable Long id, @Valid @RequestBody Rappel r) {
        return service.update(id, r);
    }

    @Operation(summary = "Supprimer un rappel")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}