package com.mediconnect.ms2.controller;

import com.mediconnect.ms2.entity.Resultat;
import com.mediconnect.ms2.service.ResultatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/analyses")
@Tag(name = "Resultats", description = "Resultat d'une analyse (0 ou 1 par analyse)")
public class ResultatController {

    private final ResultatService service;

    public ResultatController(ResultatService service) {
        this.service = service;
    }

    @PostMapping("/{analyseId}/result")
    @Operation(summary = "Saisir le resultat d'une analyse")
    @ApiResponse(responseCode = "201", description = "Resultat cree (en-tete Location)")
    @ApiResponse(responseCode = "409", description = "L'analyse a deja un resultat")
    public ResponseEntity<Resultat> create(@PathVariable Long analyseId, @Valid @RequestBody Resultat resultat) {
        Resultat cree = service.create(analyseId, resultat);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @GetMapping("/results")
    @Operation(summary = "Lister tous les resultats")
    public List<Resultat> getAll() {
        return service.findAll();
    }

    @GetMapping("/{analyseId}/result")
    @Operation(summary = "Afficher le resultat d'une analyse")
    @ApiResponse(responseCode = "404", description = "Analyse introuvable ou pas encore de resultat")
    public Resultat get(@PathVariable Long analyseId) {
        return service.findByAnalyse(analyseId);
    }

    @PutMapping("/{analyseId}/result")
    @Operation(summary = "Modifier le resultat d'une analyse")
    public Resultat update(@PathVariable Long analyseId, @Valid @RequestBody Resultat resultat) {
        return service.update(analyseId, resultat);
    }

    @DeleteMapping("/{analyseId}/result")
    @Operation(summary = "Supprimer le resultat d'une analyse")
    @ApiResponse(responseCode = "204", description = "Resultat supprime")
    public ResponseEntity<Void> delete(@PathVariable Long analyseId) {
        service.delete(analyseId);
        return ResponseEntity.noContent().build();
    }
}
