package com.mediconnect.ms2.dto;

import com.mediconnect.ms2.enums.Interpretation;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;

@Schema(description = "Resultat renvoye par l'API")
public record ResultatResponse(
        @Schema(example = "1") Long id,
        Map<String, Object> valeurs,
        String unite,
        Interpretation interpretation,
        LocalDateTime dateResultat,
        @Schema(example = "1") Long analyseId
) {
}
