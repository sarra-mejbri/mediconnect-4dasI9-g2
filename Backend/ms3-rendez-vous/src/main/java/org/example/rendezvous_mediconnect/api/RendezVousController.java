package org.example.rendezvous_mediconnect.api;

import org.example.rendezvous_mediconnect.api.dto.DemandeRendezVousResponse;
import org.example.rendezvous_mediconnect.api.dto.TraitementsPatientResponse;
import org.example.rendezvous_mediconnect.security.UtilisateurConnecte;
import org.example.rendezvous_mediconnect.service.DemandeRendezVousService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.rendezvous_mediconnect.api.dto.RendezVousResponse;
import org.example.rendezvous_mediconnect.api.dto.RendezVousUpdateRequest;
import org.example.rendezvous_mediconnect.api.dto.ReservationRequest;
import org.example.rendezvous_mediconnect.api.dto.StatutRequest;
import org.example.rendezvous_mediconnect.service.RendezVousService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@Tag(name = "Rendez-vous", description = "Réservation et suivi des rendez-vous médicaux")
public class RendezVousController {
    private final RendezVousService rendezVousService;
    private final DemandeRendezVousService demandeService;
    private final UtilisateurConnecte utilisateur;

    public RendezVousController(RendezVousService rendezVousService, DemandeRendezVousService demandeService,
                                UtilisateurConnecte utilisateur) {
        this.rendezVousService = rendezVousService;
        this.demandeService = demandeService;
        this.utilisateur = utilisateur;
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Réserver un créneau (un patient réserve pour lui-même ; aussi appelé par MS6)")
    public RendezVousResponse reserve(
            @Valid @RequestBody ReservationRequest request) {
        utilisateur.verifierAcces(request.patientId());
        return rendezVousService.reserve(request, request.patientId());
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping
    @Operation(summary = "Lister les rendez-vous")
    public List<RendezVousResponse> findAll(
            Authentication authentication) {
        return rendezVousService.findAll(utilisateur.identifiant(), authentication);
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @GetMapping("/requests")
    @Operation(summary = "Demandes de rendez-vous prioritaires à traiter (résultats d'analyse critiques)")
    public List<DemandeRendezVousResponse> findRequests() {
        return demandeService.findATraiter();
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PatchMapping("/requests/{id}/done")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marquer une demande prioritaire comme traitée")
    public void markRequestDone(@PathVariable Long id) {
        demandeService.marquerTraitee(id);
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/{id}")
    @Operation(summary = "Consulter un rendez-vous")
    public RendezVousResponse findById(
            @PathVariable Long id,
            Authentication authentication) {
        return rendezVousService.findById(id, utilisateur.identifiant(), authentication);
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un rendez-vous")
    public RendezVousResponse update(
            @PathVariable Long id,
            @Valid @RequestBody RendezVousUpdateRequest request,
            Authentication authentication) {
        return rendezVousService.update(id, request, utilisateur.identifiant(), authentication);
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PatchMapping("/{id}/status")
    @Operation(summary = "Changer le statut d’un rendez-vous")
    public RendezVousResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatutRequest request,
            Authentication authentication) {
        return rendezVousService.changeStatus(id, request, utilisateur.identifiant(), authentication);
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Annuler un rendez-vous")
    public RendezVousResponse cancel(
            @PathVariable Long id,
            Authentication authentication) {
        return rendezVousService.cancel(id, utilisateur.identifiant(), authentication);
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Annuler un rendez-vous en conservant son historique")
    public RendezVousResponse delete(
            @PathVariable Long id,
            Authentication authentication) {
        return rendezVousService.cancel(id, utilisateur.identifiant(), authentication);
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/patient/{patientId}/treatments")
    @Operation(summary = "Récupérer les traitements d'un patient via MS4")
    public TraitementsPatientResponse getPatientTreatments(@PathVariable String patientId) {
        utilisateur.verifierAcces(patientId);
        return rendezVousService.getPatientTreatments(patientId);
    }
}
