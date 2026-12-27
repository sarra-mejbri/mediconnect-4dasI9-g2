package tn.esprit.traitements.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.traitements.enums.TypeRappel;

import java.time.LocalDateTime;

@Schema(description = "Donnees pour creer ou modifier un rappel")
public record RappelRequest(
        @Schema(example = "P001")
        @NotBlank(message = "patientId est obligatoire")
        String patientId,

        @NotNull(message = "type est obligatoire")
        TypeRappel type,

        @Schema(example = "2026-12-26T07:30:00")
        @NotNull(message = "dateEnvoi est obligatoire")
        LocalDateTime dateEnvoi,

        @Schema(example = "Pensez a prendre votre traitement")
        @NotBlank(message = "message est obligatoire")
        String message,

        boolean envoye
) {
}
