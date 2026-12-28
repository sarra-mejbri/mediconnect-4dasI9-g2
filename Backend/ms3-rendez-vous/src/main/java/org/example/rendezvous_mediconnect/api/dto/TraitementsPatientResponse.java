package org.example.rendezvous_mediconnect.api.dto;

import org.example.rendezvous_mediconnect.client.TreatmentDto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** Traitements lus dans MS4. "message" est rempli seulement si MS4 ne repond pas (la liste est alors vide). */
public record TraitementsPatientResponse(
        List<TreatmentDto> traitements,
        @Schema(nullable = true, example = "Traitements indisponibles") String message
) {}
