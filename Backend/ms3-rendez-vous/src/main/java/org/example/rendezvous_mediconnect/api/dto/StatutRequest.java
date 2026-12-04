package org.example.rendezvous_mediconnect.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import org.example.rendezvous_mediconnect.domain.StatutRendezVous;

public record StatutRequest(@Schema(example = "CONFIRME") @NotNull StatutRendezVous statut) {}
