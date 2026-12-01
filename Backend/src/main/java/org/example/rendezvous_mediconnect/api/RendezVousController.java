package org.example.rendezvous_mediconnect.api;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.example.rendezvous_mediconnect.api.dto.RendezVousResponse;
import org.example.rendezvous_mediconnect.api.dto.RendezVousUpdateRequest;
import org.example.rendezvous_mediconnect.api.dto.ReservationRequest;
import org.example.rendezvous_mediconnect.api.dto.StatutRequest;
import org.example.rendezvous_mediconnect.service.RendezVousService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@SecurityRequirement(name = "bearerAuth")
public class RendezVousController {
    private final RendezVousService rendezVousService;

    public RendezVousController(RendezVousService rendezVousService) {
        this.rendezVousService = rendezVousService;
    }

    @PostMapping
    public ResponseEntity<RendezVousResponse> reserve(@Valid @RequestBody ReservationRequest request,
                                                        Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rendezVousService.reserve(request, authentication));
    }

    @GetMapping
    public List<RendezVousResponse> findAll(Authentication authentication) {
        return rendezVousService.findAllForCurrentUser(authentication);
    }

    @GetMapping("/{id}")
    public RendezVousResponse findById(@PathVariable Long id, Authentication authentication) {
        return rendezVousService.findById(id, authentication);
    }

    @PutMapping("/{id}")
    public RendezVousResponse update(@PathVariable Long id, @Valid @RequestBody RendezVousUpdateRequest request,
                                     Authentication authentication) {
        return rendezVousService.update(id, request, authentication);
    }

    @PatchMapping("/{id}/status")
    public RendezVousResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatutRequest request,
                                           Authentication authentication) {
        return rendezVousService.changeStatus(id, request, authentication);
    }

    @PatchMapping("/{id}/cancel")
    public RendezVousResponse cancel(@PathVariable Long id, Authentication authentication) {
        return rendezVousService.cancel(id, authentication);
    }

    @DeleteMapping("/{id}")
    public RendezVousResponse delete(@PathVariable Long id, Authentication authentication) {
        // Appointment deletion is logical: the canceled row remains available for history.
        return rendezVousService.cancel(id, authentication);
    }
}
