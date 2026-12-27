package org.example.rendezvous_mediconnect.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReservationRequest(
        @NotBlank @Size(max = 255) String patientId,
        @NotNull Long creneauId,
        @NotBlank @Size(max = 1000) String motif
) {}
