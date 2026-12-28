package org.example.rendezvous_mediconnect.api;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.rendezvous_mediconnect.api.dto.CreneauRequest;
import org.example.rendezvous_mediconnect.api.dto.CreneauResponse;
import org.example.rendezvous_mediconnect.service.CreneauService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/slots")
@Tag(name = "Créneaux", description = "Gestion des créneaux de consultation")
public class CreneauController {
    private final CreneauService creneauService;

    public CreneauController(CreneauService creneauService) {
        this.creneauService = creneauService;
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un créneau pour un médecin")
    @ApiResponse(responseCode = "201", description = "Créneau créé")
    public CreneauResponse create(@Parameter(description = "Identifiant du médecin", example = "1")
                                  @RequestParam Long doctorId, @Valid @RequestBody CreneauRequest request) {
        return creneauService.create(doctorId, request);
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','ADMIN')")
    @GetMapping("/{id}")
    @Operation(summary = "Consulter un créneau")
    @ApiResponse(responseCode = "200", description = "Créneau trouvé")
    public CreneauResponse findById(
            @Parameter(description = "Identifiant d'un créneau existant", example = "900003")
            @PathVariable Long id) {
        return creneauService.findById(id);
    }

    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un créneau libre")
    @ApiResponse(responseCode = "200", description = "Créneau modifié")
    public CreneauResponse update(
            @Parameter(description = "Identifiant d'un créneau existant", example = "900003")
            @PathVariable Long id, @Valid @RequestBody CreneauRequest request) {
        return creneauService.update(id, request);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un créneau libre")
    @ApiResponse(responseCode = "200", description = "Créneau supprimé")
    public ResponseEntity<Void> delete(
            @Parameter(description = "Identifiant d'un créneau existant", example = "900003")
            @PathVariable Long id) {
        creneauService.delete(id);
        return ResponseEntity.ok().build();
    }
}
