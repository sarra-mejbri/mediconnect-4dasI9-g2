package org.example.rendezvous_mediconnect.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RendezVousUpdateRequest(@NotBlank @Size(max = 1000) String motif) {}
