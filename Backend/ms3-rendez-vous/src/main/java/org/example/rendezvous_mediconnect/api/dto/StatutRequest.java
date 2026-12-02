package org.example.rendezvous_mediconnect.api.dto;

import jakarta.validation.constraints.NotNull;
import org.example.rendezvous_mediconnect.domain.StatutRendezVous;

public record StatutRequest(@NotNull StatutRendezVous statut) {}
