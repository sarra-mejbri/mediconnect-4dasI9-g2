package org.example.rendezvous_mediconnect.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record MedecinRequest(
        @Schema(example = "doctor-demo-200") @NotBlank String userId,
        @Schema(example = "Dr Demo") @NotBlank String nom,
        @Schema(example = "Cardiologie") @NotBlank String specialite,
        @Schema(example = "Tunis") @NotBlank String ville
) {}
