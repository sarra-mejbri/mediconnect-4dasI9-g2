package com.mediconnect.ms2.dto;

import com.mediconnect.ms2.enums.Priorite;
import com.mediconnect.ms2.enums.StatutDemande;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Schema(description = "Donnees pour creer ou modifier une demande d'analyse")
public record DemandeAnalyseRequest(
        @Schema(description = "Code du patient", example = "P001")
        @NotBlank(message = "Le patient est obligatoire")
        @Size(max = 50)
        String patientId,

        @Schema(description = "Code du medecin prescripteur", example = "M001")
        @NotBlank(message = "Le medecin est obligatoire")
        @Size(max = 50)
        String medecinId,

        @Schema(example = "2027-01-05T08:30:00")
        @NotNull(message = "La date de prelevement est obligatoire")
        LocalDateTime datePrelevement,

        @Schema(description = "Facultative : URGENTE si le patient est hospitalise (MS6), sinon NORMALE", example = "NORMALE")
        Priorite priorite,

        @Schema(description = "Ignore a la creation (toujours EN_ATTENTE)", example = "EN_ATTENTE")
        StatutDemande statut
) {
}
