package tn.esprit.traitements.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.traitements.enums.StatutTraitement;

import java.time.LocalDate;

@Schema(description = "Donnees pour creer ou modifier un traitement")
public record TraitementRequest(
        @Schema(description = "Code du patient", example = "P001")
        @NotBlank(message = "patientId est obligatoire")
        String patientId,

        @Schema(description = "Code du medecin prescripteur", example = "M001")
        @NotBlank(message = "medecinId est obligatoire")
        String medecinId,

        @Schema(example = "2026-12-26")
        @NotNull(message = "dateDebut est obligatoire")
        LocalDate dateDebut,

        @Schema(description = "Facultative", example = "2027-01-05", nullable = true)
        LocalDate dateFin,

        @Schema(description = "EN_COURS par defaut a la creation", nullable = true)
        StatutTraitement statut
) {
}
