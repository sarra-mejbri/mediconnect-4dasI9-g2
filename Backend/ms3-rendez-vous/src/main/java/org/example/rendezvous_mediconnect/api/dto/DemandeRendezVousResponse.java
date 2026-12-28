package org.example.rendezvous_mediconnect.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record DemandeRendezVousResponse(
        Long id,
        @Schema(example = "P001") String patientId,
        @Schema(example = "2") Long demandeAnalyseId,
        @Schema(example = "Résultat d'analyse critique") String motif,
        boolean prioritaire,
        LocalDateTime date
) {}
