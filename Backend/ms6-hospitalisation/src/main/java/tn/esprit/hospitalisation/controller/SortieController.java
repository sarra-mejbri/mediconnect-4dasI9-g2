package tn.esprit.hospitalisation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.hospitalisation.entity.Sortie;
import tn.esprit.hospitalisation.service.SortieService;

import java.net.URI;

@Tag(name = "Sorties")
@RestController
@RequestMapping("/api/admissions/{admissionId}/discharge")
@RequiredArgsConstructor
public class SortieController {

    private final SortieService service;

    @Operation(summary = "Enregistrer la sortie (409 si le patient est déjà sorti)")
    @PostMapping
    public ResponseEntity<Sortie> create(@PathVariable Long admissionId, @Valid @RequestBody Sortie s) {
        Sortie saved = service.create(admissionId, s);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Consulter la sortie d'une admission")
    @GetMapping
    public Sortie find(@PathVariable Long admissionId) {
        return service.findByAdmission(admissionId);
    }

    @Operation(summary = "Modifier la sortie")
    @PutMapping
    public Sortie update(@PathVariable Long admissionId, @Valid @RequestBody Sortie s) {
        return service.update(admissionId, s);
    }

    @Operation(summary = "Annuler la sortie (l'admission repasse EN_COURS)")
    @DeleteMapping
    public ResponseEntity<Void> delete(@PathVariable Long admissionId) {
        service.delete(admissionId);
        return ResponseEntity.noContent().build();
    }
}
