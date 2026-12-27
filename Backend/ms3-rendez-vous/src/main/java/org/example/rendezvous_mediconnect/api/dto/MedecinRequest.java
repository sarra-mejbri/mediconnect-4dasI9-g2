package org.example.rendezvous_mediconnect.api.dto;

import jakarta.validation.constraints.NotBlank;

public record MedecinRequest(
        @NotBlank String userId,
        @NotBlank String nom,
        @NotBlank String specialite,
        @NotBlank String ville
) {}
