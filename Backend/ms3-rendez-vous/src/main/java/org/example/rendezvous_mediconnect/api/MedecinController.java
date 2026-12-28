package org.example.rendezvous_mediconnect.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.rendezvous_mediconnect.api.dto.CreneauRequest;
import org.example.rendezvous_mediconnect.api.dto.CreneauResponse;
import org.example.rendezvous_mediconnect.api.dto.MedecinRequest;
import org.example.rendezvous_mediconnect.api.dto.MedecinResponse;
import org.example.rendezvous_mediconnect.service.CreneauService;
import org.example.rendezvous_mediconnect.service.MedecinService;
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

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@Tag(name = "Médecins", description = "Gestion des médecins et de leurs créneaux")
public class MedecinController {
    private final MedecinService medecinService;
    private final CreneauService creneauService;

    public MedecinController(MedecinService medecinService, CreneauService creneauService) {
        this.medecinService = medecinService;
        this.creneauService = creneauService;
    }

    @GetMapping
    @Operation(summary = "Lister les médecins")
    public List<MedecinResponse> findAll(@RequestParam(required = false) String specialite,
                                        @RequestParam(required = false) String ville) {
        return medecinService.findAll(specialite, ville);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un médecin")
    public MedecinResponse findById(@PathVariable Long id) {
        return medecinService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Créer un médecin")
    public MedecinResponse create(@Valid @RequestBody MedecinRequest request) {
        return medecinService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un médecin")
    public MedecinResponse update(@PathVariable Long id, @Valid @RequestBody MedecinRequest request) {
        return medecinService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un médecin sans créneau")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        medecinService.delete(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/slots")
    @Operation(summary = "Lister les créneaux d’un médecin")
    public List<CreneauResponse> findSlots(@PathVariable Long id) {
        return creneauService.findByMedecin(id);
    }

    @PostMapping("/{id}/slots")
    @Operation(summary = "Créer un créneau pour un médecin")
    public CreneauResponse createSlot(@PathVariable Long id,
                                      @Valid @RequestBody CreneauRequest request) {
        return creneauService.create(id, request);
    }
}
