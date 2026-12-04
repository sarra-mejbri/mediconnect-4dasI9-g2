package org.example.rendezvous_mediconnect.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RendezVousUpdateRequest(
        @Schema(example = "Motif de consultation modifié")
        @NotBlank @Size(max = 1000) String motif
) {}
