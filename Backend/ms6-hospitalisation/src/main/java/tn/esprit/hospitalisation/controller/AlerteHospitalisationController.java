package tn.esprit.hospitalisation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.hospitalisation.entity.AlerteHospitalisation;
import tn.esprit.hospitalisation.service.AlerteHospitalisationService;

import java.util.List;

@Tag(name = "Alertes d'hospitalisation")
@RestController
@RequestMapping("/api/admissions/alerts")
@RequiredArgsConstructor
public class AlerteHospitalisationController {

    private final AlerteHospitalisationService service;

    @Operation(summary = "Lister les alertes à traiter (résultats critiques reçus de MS2) ; traitee=true : historique")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @GetMapping
    public List<AlerteHospitalisation> findAll(@RequestParam(required = false) String patientId,
                                               @RequestParam(defaultValue = "false") boolean traitee) {
        return service.findAll(patientId, traitee);
    }

    @Operation(summary = "Ignorer une alerte (hospitalisation non nécessaire)")
    @PreAuthorize("hasAnyRole('MEDECIN','ADMIN')")
    @PutMapping("/{id}/ignore")
    public AlerteHospitalisation ignorer(@PathVariable Long id) {
        return service.marquerTraitee(id);
    }
}
