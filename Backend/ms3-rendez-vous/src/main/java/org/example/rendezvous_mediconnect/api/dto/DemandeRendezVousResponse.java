package org.example.rendezvous_mediconnect.api.dto;

import org.example.rendezvous_mediconnect.domain.DemandeRendezVous;

import java.time.LocalDateTime;

public record DemandeRendezVousResponse(
        Long id,
        String patientId,
        Long demandeAnalyseId,
        String motif,
        LocalDateTime date,
        boolean prioritaire
) {
    public static DemandeRendezVousResponse from(DemandeRendezVous demande) {
        return new DemandeRendezVousResponse(
                demande.getId(),
                demande.getPatientId(),
                demande.getDemandeAnalyseId(),
                demande.getMotif(),
                demande.getDate(),
                demande.isPrioritaire());
    }
}
