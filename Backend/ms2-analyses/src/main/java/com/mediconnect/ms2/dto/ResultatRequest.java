package com.mediconnect.ms2.dto;

import com.mediconnect.ms2.enums.Interpretation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Map;

@Schema(description = "Donnees pour saisir ou modifier un resultat")
public record ResultatRequest(
        @Schema(description = "Mesures, format libre selon l'analyse", example = "{\"glycemie\": 1.05}")
        @NotEmpty(message = "Les valeurs sont obligatoires")
        Map<String, Object> valeurs,

        @Schema(example = "g/L")
        @Size(max = 20)
        String unite,

        @Schema(example = "NORMAL")
        @NotNull(message = "L'interpretation est obligatoire")
        Interpretation interpretation,

        @Schema(description = "Date du jour si absente", example = "2027-01-05T15:00:00")
        LocalDateTime dateResultat
) {
}
