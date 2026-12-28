package com.mediconnect.ms2.dto;

import com.mediconnect.ms2.enums.Priorite;
import com.mediconnect.ms2.enums.StatutDemande;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Demande d'analyse renvoyee par l'API")
public record DemandeAnalyseResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "P001") String patientId,
        @Schema(example = "M001") String medecinId,
        LocalDateTime datePrelevement,
        Priorite priorite,
        StatutDemande statut,
        @Schema(example = "1") Long laboratoireId
) {
}
