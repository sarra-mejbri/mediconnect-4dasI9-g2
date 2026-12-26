package tn.esprit.traitements.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Prescription renvoyee par l'API (avec le medicament lu dans MS1)")
public record PrescriptionResponse(
        @Schema(example = "2") Long id,
        @Schema(example = "3") Long medicamentId,
        String posologie,
        int frequenceParJour,
        String heuresPrise,
        @Schema(example = "1") Long traitementId,
        @Schema(description = "Infos de MS1 (OpenFeign), null si MS1 est indisponible", nullable = true)
        MedicamentDTO medicament
) {
}
