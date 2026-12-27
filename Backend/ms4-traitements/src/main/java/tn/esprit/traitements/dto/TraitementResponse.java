package tn.esprit.traitements.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.traitements.enums.StatutTraitement;

import java.time.LocalDate;

@Schema(description = "Traitement renvoye par l'API")
public record TraitementResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "P001") String patientId,
        @Schema(example = "M001") String medecinId,
        LocalDate dateDebut,
        @Schema(nullable = true) LocalDate dateFin,
        StatutTraitement statut
) {
}
