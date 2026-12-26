package tn.esprit.traitements.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import tn.esprit.traitements.enums.StatutPrise;

import java.time.LocalDateTime;

@Schema(description = "Donnees pour planifier ou modifier une prise")
public record PriseRequest(
        @Schema(example = "2026-12-26T08:00:00")
        @NotNull(message = "datePrevue est obligatoire")
        LocalDateTime datePrevue,

        @Schema(description = "Renseignee quand le patient confirme", nullable = true)
        LocalDateTime datePrise,

        @Schema(description = "PREVUE par defaut", nullable = true)
        StatutPrise statut
) {
}
