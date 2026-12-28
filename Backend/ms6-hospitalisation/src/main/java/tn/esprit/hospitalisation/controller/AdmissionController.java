package tn.esprit.hospitalisation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.hospitalisation.entity.Admission;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.metrics.MetriquesHospitalisation;
import tn.esprit.hospitalisation.producer.HospitalisationProducer;
import tn.esprit.hospitalisation.security.UtilisateurConnecte;
import tn.esprit.hospitalisation.service.AdmissionService;

import java.net.URI;
import java.util.List;

@Tag(name = "Admissions")
@RestController
@RequestMapping("/api/admissions")
@RequiredArgsConstructor
public class AdmissionController {

    private final AdmissionService service;
    private final HospitalisationProducer producer;
    private final MetriquesHospitalisation metriques;
    private final UtilisateurConnecte utilisateur;

    @Operation(summary = "Admettre un patient")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping
    public ResponseEntity<Admission> create(@Valid @RequestBody Admission a) {
        Admission saved = service.create(a);
        producer.envoyerAdmissionCreee(saved);
        metriques.admissionCreee(saved.getType());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Lister les admissions (filtres optionnels : patient, statut)")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping
    public List<Admission> findAll(@RequestParam(required = false) String patientId,
                                   @RequestParam(required = false) StatutSejour statut) {
        // Un patient ne voit que ses propres admissions
        if (utilisateur.estPatient()) patientId = utilisateur.patientId();
        return service.findAll(patientId, statut);
    }

    @Operation(summary = "Consulter une admission")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping("/{id}")
    public Admission findById(@PathVariable Long id) {
        Admission a = service.findById(id);
        utilisateur.verifierAcces(a.getPatientId());
        return a;
    }

    @Operation(summary = "Modifier une admission")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/{id}")
    public Admission update(@PathVariable Long id, @Valid @RequestBody Admission a) {
        return service.update(id, a);
    }

    @Operation(summary = "Supprimer une admission (et ses séjours / sa sortie)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
