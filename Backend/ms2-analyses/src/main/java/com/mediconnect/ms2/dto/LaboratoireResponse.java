package com.mediconnect.ms2.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Laboratoire renvoye par l'API")
public record LaboratoireResponse(
        @Schema(example = "1") Long id,
        String nom,
        String adresse,
        String ville,
        String telephone
) {
}
