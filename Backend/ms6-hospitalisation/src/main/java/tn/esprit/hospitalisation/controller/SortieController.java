package tn.esprit.hospitalisation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.hospitalisation.dto.SortieRequest;
import tn.esprit.hospitalisation.entity.Sortie;
import tn.esprit.hospitalisation.metrics.MetriquesHospitalisation;
import tn.esprit.hospitalisation.producer.HospitalisationProducer;
import tn.esprit.hospitalisation.security.UtilisateurConnecte;
import tn.esprit.hospitalisation.service.RendezVousSuiviService;
import tn.esprit.hospitalisation.service.SortieService;

import java.net.URI;

@Tag(name = "Sorties")
@RestController
@RequestMapping("/api/admissions/{admissionId}/discharge")
@RequiredArgsConstructor
public class SortieController {

    private final SortieService service;
    private final RendezVousSuiviService rendezVousSuivi;
    private final HospitalisationProducer producer;
    private final MetriquesHospitalisation metriques;
    private final UtilisateurConnecte utilisateur;

    @Operation(summary = "Enregistrer la sortie (409 si le patient est déjà sorti)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping
    public ResponseEntity<Sortie> create(@PathVariable Long admissionId, @Valid @RequestBody SortieRequest request) {
        Sortie saved = service.create(admissionId, request);
        producer.envoyerSortieEnregistree(saved);
        metriques.sortieEnregistree(saved.getType());
        saved = rendezVousSuivi.planifier(saved, request.creneauId());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "Consulter la sortie d'une admission")
    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping
    public Sortie find(@PathVariable Long admissionId) {
        Sortie s = service.findByAdmission(admissionId);
        utilisateur.verifierAcces(s.getAdmission().getPatientId());
        return s;
    }

    @Operation(summary = "Modifier la sortie (avec creneauId : planifie le rendez-vous de suivi)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping
    public Sortie update(@PathVariable Long admissionId, @Valid @RequestBody SortieRequest request) {
        return rendezVousSuivi.planifier(service.update(admissionId, request), request.creneauId());
    }

    @Operation(summary = "Annuler la sortie (l'admission et le séjour repassent EN_COURS)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @DeleteMapping
    public ResponseEntity<Void> delete(@PathVariable Long admissionId) {
        service.delete(admissionId);
        return ResponseEntity.noContent().build();
    }
}
