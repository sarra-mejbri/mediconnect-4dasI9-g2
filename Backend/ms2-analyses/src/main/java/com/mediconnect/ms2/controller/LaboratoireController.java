package com.mediconnect.ms2.controller;

import com.mediconnect.ms2.dto.LaboratoireRequest;
import com.mediconnect.ms2.dto.LaboratoireResponse;
import com.mediconnect.ms2.entity.Laboratoire;
import com.mediconnect.ms2.mapper.AnalyseMapper;
import com.mediconnect.ms2.service.LaboratoireService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/labs")
@Tag(name = "Laboratoires", description = "CRUD des laboratoires d'analyses (MS2)")
public class LaboratoireController {

    private final LaboratoireService service;

    public LaboratoireController(LaboratoireService service) {
        this.service = service;
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping
    @Operation(summary = "Lister les laboratoires (filtre optionnel par ville)")
    @ApiResponse(responseCode = "200", description = "Liste des laboratoires")
    public List<LaboratoireResponse> getAll(
            @Parameter(description = "Ville, ex : Tunis") @RequestParam(required = false) String ville) {
        return service.findAll(ville).stream().map(AnalyseMapper::toResponse).toList();
    }

    @PreAuthorize("hasAnyRole('PATIENT','MEDECIN','PHARMACIEN','LABORANTIN','ADMIN')")
    @GetMapping("/{id}")
    @Operation(summary = "Afficher un laboratoire par son id")
    @ApiResponse(responseCode = "200", description = "Laboratoire trouve")
    @ApiResponse(responseCode = "404", description = "Laboratoire introuvable")
    public LaboratoireResponse getById(@PathVariable Long id) {
        return AnalyseMapper.toResponse(service.findById(id));
    }

    @PreAuthorize("hasAnyRole('ADMIN')")
    @PostMapping
    @Operation(summary = "Ajouter un laboratoire")
    @ApiResponse(responseCode = "201", description = "Laboratoire cree (en-tete Location)")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    public ResponseEntity<LaboratoireResponse> create(@Valid @RequestBody LaboratoireRequest request) {
        Laboratoire cree = service.create(AnalyseMapper.toEntity(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cree.getId()).toUri();
        return ResponseEntity.created(location).body(AnalyseMapper.toResponse(cree));
    }

    @PreAuthorize("hasAnyRole('ADMIN')")
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un laboratoire")
    @ApiResponse(responseCode = "200", description = "Laboratoire modifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "404", description = "Laboratoire introuvable")
    public LaboratoireResponse update(@PathVariable Long id, @Valid @RequestBody LaboratoireRequest request) {
        return AnalyseMapper.toResponse(service.update(id, AnalyseMapper.toEntity(request)));
    }

    @PreAuthorize("hasAnyRole('ADMIN')")
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un laboratoire")
    @ApiResponse(responseCode = "204", description = "Laboratoire supprime")
    @ApiResponse(responseCode = "404", description = "Laboratoire introuvable")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
