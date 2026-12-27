package tn.esprit.hospitalisation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.hospitalisation.entity.Chambre;
import tn.esprit.hospitalisation.service.ChambreService;

import java.net.URI;
import java.util.List;

@Tag(name = "Chambres")
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class ChambreController {

    private final ChambreService service;

    @Operation(summary = "Créer une chambre")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<Chambre> create(@Valid @RequestBody Chambre c) {
        Chambre saved = service.create(c);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Lister les chambres (filtre optionnel par service)")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping
    public List<Chambre> findAll(@RequestParam(required = false) String service) {
        return this.service.findAll(service);
    }

    @Operation(summary = "Lister les chambres libres (filtre optionnel par service)")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping("/available")
    public List<Chambre> findAvailable(@RequestParam(required = false) String service) {
        return this.service.findAvailable(service);
    }

    @Operation(summary = "Consulter une chambre")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping("/{id}")
    public Chambre findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @Operation(summary = "Modifier une chambre")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public Chambre update(@PathVariable Long id, @Valid @RequestBody Chambre c) {
        return service.update(id, c);
    }

    @Operation(summary = "Supprimer une chambre (refusé si elle a des séjours)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
