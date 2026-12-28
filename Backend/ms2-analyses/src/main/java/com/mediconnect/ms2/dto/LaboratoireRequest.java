package com.mediconnect.ms2.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Donnees pour creer ou modifier un laboratoire")
public record LaboratoireRequest(
        @Schema(example = "Laboratoire Pasteur")
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100)
        String nom,

        @Schema(example = "12 avenue Habib Bourguiba")
        @NotBlank(message = "L'adresse est obligatoire")
        @Size(max = 200)
        String adresse,

        @Schema(example = "Tunis")
        @NotBlank(message = "La ville est obligatoire")
        @Size(max = 60)
        String ville,

        @Schema(description = "Facultatif", example = "71 123 456")
        @Pattern(regexp = "^\\+?[0-9 ]{8,15}$", message = "Numero de telephone invalide")
        String telephone
) {
}
