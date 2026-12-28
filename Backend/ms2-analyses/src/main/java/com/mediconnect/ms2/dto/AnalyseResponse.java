package com.mediconnect.ms2.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Analyse renvoyee par l'API")
public record AnalyseResponse(
        @Schema(example = "1") Long id,
        String type,
        String description,
        @Schema(example = "1") Long demandeId
) {
}
