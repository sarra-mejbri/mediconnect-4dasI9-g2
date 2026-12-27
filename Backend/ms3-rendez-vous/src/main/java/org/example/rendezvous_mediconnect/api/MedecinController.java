package org.example.rendezvous_mediconnect.api;

import jakarta.validation.Valid;
import org.example.rendezvous_mediconnect.api.dto.CreneauRequest;
import org.example.rendezvous_mediconnect.api.dto.CreneauResponse;
import org.example.rendezvous_mediconnect.api.dto.MedecinRequest;
import org.example.rendezvous_mediconnect.api.dto.MedecinResponse;
import org.example.rendezvous_mediconnect.service.CreneauService;
import org.example.rendezvous_mediconnect.service.MedecinService;
import org.springframework.http.HttpStatus;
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
public class MedecinController {
    private final MedecinService medecinService;
    private final CreneauService creneauService;

    public MedecinController(MedecinService medecinService, CreneauService creneauService) {
        this.medecinService = medecinService;
        this.creneauService = creneauService;
    }

    @GetMapping
    public List<MedecinResponse> findAll(@RequestParam(required = false) String specialite,
                                        @RequestParam(required = false) String ville) {
        return medecinService.findAll(specialite, ville);
    }

    @GetMapping("/{id}")
    public MedecinResponse findById(@PathVariable Long id) {
        return medecinService.findById(id);
    }

    @PostMapping
    public ResponseEntity<MedecinResponse> create(@Valid @RequestBody MedecinRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medecinService.create(request));
    }

    @PutMapping("/{id}")
    public MedecinResponse update(@PathVariable Long id, @Valid @RequestBody MedecinRequest request) {
        return medecinService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        medecinService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/slots")
    public List<CreneauResponse> findSlots(@PathVariable Long id) {
        return creneauService.findByMedecin(id);
    }

    @PostMapping("/{id}/slots")
    public ResponseEntity<CreneauResponse> createSlot(@PathVariable Long id,
                                                       @Valid @RequestBody CreneauRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(creneauService.create(id, request));
    }
}
