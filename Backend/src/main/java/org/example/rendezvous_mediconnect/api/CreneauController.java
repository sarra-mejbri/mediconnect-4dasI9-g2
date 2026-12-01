package org.example.rendezvous_mediconnect.api;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.example.rendezvous_mediconnect.api.dto.CreneauRequest;
import org.example.rendezvous_mediconnect.api.dto.CreneauResponse;
import org.example.rendezvous_mediconnect.service.CreneauService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/slots")
@SecurityRequirement(name = "bearerAuth")
public class CreneauController {
    private final CreneauService creneauService;

    public CreneauController(CreneauService creneauService) {
        this.creneauService = creneauService;
    }

    @GetMapping("/{id}")
    public CreneauResponse findById(@PathVariable Long id) {
        return creneauService.findById(id);
    }

    @PutMapping("/{id}")
    public CreneauResponse update(@PathVariable Long id, @Valid @RequestBody CreneauRequest request,
                                  Authentication authentication) {
        return creneauService.update(id, request, authentication);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        creneauService.delete(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
