package org.example.rendezvous_mediconnect.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.rendezvous_mediconnect.api.dto.DemandeRendezVousResponse;
import org.example.rendezvous_mediconnect.api.dto.RendezVousResponse;
import org.example.rendezvous_mediconnect.api.dto.RendezVousUpdateRequest;
import org.example.rendezvous_mediconnect.api.dto.ReservationRequest;
import org.example.rendezvous_mediconnect.api.dto.StatutRequest;
import org.example.rendezvous_mediconnect.client.TreatmentDto;
import org.example.rendezvous_mediconnect.security.UtilisateurConnecte;
import org.example.rendezvous_mediconnect.service.RendezVousService;
import org.springframework.security.access.prepost.PreAuthorize;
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
    private final UtilisateurConnecte utilisateur;

    public RendezVousController(RendezVousService rendezVousService, UtilisateurConnecte utilisateur) {
        this.rendezVousService = rendezVousService;
        this.utilisateur = utilisateur;
    }

    @PostMapping
    @Operation(summary = "Réserver un créneau")
    public RendezVousResponse reserve(@Valid @RequestBody ReservationRequest request) {
        String patientId = request.patientId();
        if (utilisateur.estPatient()) {
            String propre = utilisateur.patientId();
            if (propre.isBlank()) {
                throw new org.example.rendezvous_mediconnect.service.BusinessRuleException(
                        "Compte patient non reconnu : le username attendu est patient1, patient2, ...");
            }
            patientId = propre;
        }
        return rendezVousService.reserve(request, patientId);
    }

    @GetMapping
    @Operation(summary = "Lister les rendez-vous")
    public List<RendezVousResponse> findAll(Authentication authentication) {
        return rendezVousService.findAll(identite(), authentication);
    }

    @GetMapping("/requests")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @Operation(summary = "Lister les demandes de rendez-vous prioritaires")
    public List<DemandeRendezVousResponse> demandes() {
        return rendezVousService.demandesPrioritaires();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un rendez-vous")
    public RendezVousResponse findById(@PathVariable Long id, Authentication authentication) {
        return rendezVousService.findById(id, identite(), authentication);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un rendez-vous")
    public RendezVousResponse update(
            @PathVariable Long id,
            @Valid @RequestBody RendezVousUpdateRequest request,
            Authentication authentication) {
        return rendezVousService.update(id, request, identite(), authentication);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Changer le statut d’un rendez-vous")
    public RendezVousResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatutRequest request,
            Authentication authentication) {
        return rendezVousService.changeStatus(id, request, identite(), authentication);
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Annuler un rendez-vous")
    public RendezVousResponse cancel(@PathVariable Long id, Authentication authentication) {
        return rendezVousService.cancel(id, identite(), authentication);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Annuler un rendez-vous en conservant son historique")
    public RendezVousResponse delete(@PathVariable Long id, Authentication authentication) {
        return rendezVousService.cancel(id, identite(), authentication);
    }

    @GetMapping("/patient/{patientId}/treatments")
    @Operation(summary = "Récupérer les traitements d'un patient via MS4")
    public List<TreatmentDto> getPatientTreatments(@PathVariable String patientId) {
        if (utilisateur.estPatient()) {
            String propre = utilisateur.patientId();
            if (!propre.isBlank()) patientId = propre;
        }
        return rendezVousService.getPatientTreatments(patientId);
    }

    /** P001 pour un patient, medecin1 pour un medecin (user_id en base). */
    private String identite() {
        if (utilisateur.estPatient()) return utilisateur.patientId();
        if (utilisateur.estMedecin()) {
            String username = utilisateur.username();
            return username.isBlank() ? utilisateur.medecinId() : username;
        }
        return utilisateur.username();
    }
}
