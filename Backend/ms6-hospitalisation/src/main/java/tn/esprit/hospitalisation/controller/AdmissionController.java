package tn.esprit.hospitalisation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.hospitalisation.entity.Admission;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.service.AdmissionService;

import java.net.URI;
import java.util.List;

@Tag(name = "Admissions")
@RestController
@RequestMapping("/api/admissions")
@RequiredArgsConstructor
public class AdmissionController {

    private final AdmissionService service;

    @Operation(summary = "Admettre un patient")
    @PostMapping
    public ResponseEntity<Admission> create(@Valid @RequestBody Admission a) {
        Admission saved = service.create(a);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Lister les admissions (filtres optionnels : patient, statut)")
    @GetMapping
    public List<Admission> findAll(@RequestParam(required = false) String patientId,
                                   @RequestParam(required = false) StatutSejour statut) {
        return service.findAll(patientId, statut);
    }

    @Operation(summary = "Consulter une admission")
    @GetMapping("/{id}")
    public Admission findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @Operation(summary = "Modifier une admission")
    @PutMapping("/{id}")
    public Admission update(@PathVariable Long id, @Valid @RequestBody Admission a) {
        return service.update(id, a);
    }

    @Operation(summary = "Supprimer une admission (et ses séjours / sa sortie)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
