package tn.esprit.traitements.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.traitements.enums.StatutPrise;

import java.time.LocalDateTime;

@Schema(description = "Prise renvoyee par l'API")
public record PriseResponse(
        @Schema(example = "7") Long id,
        LocalDateTime datePrevue,
        @Schema(nullable = true) LocalDateTime datePrise,
        StatutPrise statut,
        @Schema(example = "2") Long prescriptionId
) {
}
