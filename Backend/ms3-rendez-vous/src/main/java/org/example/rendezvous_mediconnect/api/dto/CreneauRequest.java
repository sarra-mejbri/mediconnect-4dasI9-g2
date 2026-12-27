package org.example.rendezvous_mediconnect.api.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreneauRequest(
        @NotNull @Future LocalDateTime debut,
        @NotNull @Future LocalDateTime fin
) {}
