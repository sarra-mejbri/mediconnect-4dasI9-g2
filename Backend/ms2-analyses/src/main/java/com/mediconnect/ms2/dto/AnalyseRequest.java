package com.mediconnect.ms2.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Donnees pour ajouter ou modifier une analyse")
public record AnalyseRequest(
        @Schema(example = "Glycemie a jeun")
        @NotBlank(message = "Le type est obligatoire")
        @Size(max = 100)
        String type,

        @Schema(example = "Dosage du glucose sanguin")
        @Size(max = 255)
        String description
) {
}
