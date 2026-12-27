package org.example.rendezvous_mediconnect.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.rendezvous_mediconnect.api.dto.RendezVousResponse;
import org.example.rendezvous_mediconnect.api.dto.RendezVousUpdateRequest;
import org.example.rendezvous_mediconnect.api.dto.ReservationRequest;
import org.example.rendezvous_mediconnect.api.dto.StatutRequest;
import org.example.rendezvous_mediconnect.client.TreatmentDto;
import org.example.rendezvous_mediconnect.service.RendezVousService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

    public RendezVousController(RendezVousService rendezVousService) {
        this.rendezVousService = rendezVousService;
    }

    @PostMapping
    @Operation(summary = "Réserver un créneau")
    public RendezVousResponse reserve(
            @Valid @RequestBody ReservationRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return rendezVousService.reserve(request, jwt.getSubject());
    }

    @GetMapping
    @Operation(summary = "Lister les rendez-vous")
    public List<RendezVousResponse> findAll(
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        return rendezVousService.findAll(jwt.getSubject(), authentication);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un rendez-vous")
    public RendezVousResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        return rendezVousService.findById(id, jwt.getSubject(), authentication);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un rendez-vous")
    public RendezVousResponse update(
            @PathVariable Long id,
            @Valid @RequestBody RendezVousUpdateRequest request,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        return rendezVousService.update(id, request, jwt.getSubject(), authentication);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Changer le statut d’un rendez-vous")
    public RendezVousResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatutRequest request,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        return rendezVousService.changeStatus(id, request, jwt.getSubject(), authentication);
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Annuler un rendez-vous")
    public RendezVousResponse cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        return rendezVousService.cancel(id, jwt.getSubject(), authentication);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Annuler un rendez-vous en conservant son historique")
    public RendezVousResponse delete(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        return rendezVousService.cancel(id, jwt.getSubject(), authentication);
    }

    @GetMapping("/patient/{patientId}/treatments")
    @Operation(summary = "Récupérer les traitements d'un patient via MS4")
    public List<TreatmentDto> getPatientTreatments(@PathVariable String patientId) {
        return rendezVousService.getPatientTreatments(patientId);
    }
}
