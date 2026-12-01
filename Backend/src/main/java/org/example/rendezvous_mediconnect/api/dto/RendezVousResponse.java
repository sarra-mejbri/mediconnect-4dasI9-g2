package org.example.rendezvous_mediconnect.api.dto;

import org.example.rendezvous_mediconnect.domain.StatutRendezVous;

import java.time.LocalDateTime;

public record RendezVousResponse(
        Long id,
        String patientId,
        String motif,
        StatutRendezVous statut,
        LocalDateTime creeLe,
        Long creneauId,
        LocalDateTime debut,
        LocalDateTime fin,
        Long medecinId,
        String nomMedecin
) {}
