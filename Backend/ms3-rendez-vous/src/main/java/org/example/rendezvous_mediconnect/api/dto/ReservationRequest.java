package org.example.rendezvous_mediconnect.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReservationRequest(
        @Schema(example = "900001") @NotNull Long creneauId,
        @Schema(example = "patient-demo-200") @NotBlank @Size(max = 255) String patientId,
        @Schema(example = "Consultation de démonstration") @NotBlank @Size(max = 1000) String motif
) {}
