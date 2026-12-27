package tn.esprit.traitements.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.traitements.enums.TypeRappel;

import java.time.LocalDateTime;

@Schema(description = "Rappel renvoye par l'API")
public record RappelResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "P001") String patientId,
        TypeRappel type,
        LocalDateTime dateEnvoi,
        String message,
        boolean envoye,
        @Schema(description = "Prise liee (rappel de prise), sinon null", nullable = true) Long priseId
) {
}
