package org.example.rendezvous_mediconnect.client;

import java.time.LocalDate;

/** Traitement renvoye par MS4 (GET /api/treatments) */
public record TreatmentDto(
        Long id,
        String patientId,
        String medecinId,
        LocalDate dateDebut,
        LocalDate dateFin,
        String statut
) {}
