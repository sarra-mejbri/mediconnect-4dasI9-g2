package org.example.rendezvous_mediconnect.api.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record CreneauRequest(
        @Schema(description = "Début du créneau (date future)", example = "2030-01-01T09:00:00")
        @NotNull @Future LocalDateTime debut,
        @Schema(description = "Fin du créneau, après le début (date future)", example = "2030-01-01T09:30:00")
        @NotNull @Future LocalDateTime fin
) {}
