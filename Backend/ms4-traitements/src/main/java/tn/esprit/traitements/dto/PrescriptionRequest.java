package tn.esprit.traitements.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Donnees pour ajouter ou modifier une prescription")
public record PrescriptionRequest(
        @Schema(description = "Identifiant d'un medicament de MS1", example = "3")
        @NotNull(message = "medicamentId est obligatoire")
        Long medicamentId,

        @Schema(example = "1 comprime apres le repas")
        @NotBlank(message = "posologie est obligatoire")
        String posologie,

        @Schema(example = "2")
        @Min(value = 1, message = "frequenceParJour doit etre au moins 1")
        int frequenceParJour,

        @Schema(description = "Heures de prise separees par des virgules", example = "08:00,20:00")
        String heuresPrise
) {
}
