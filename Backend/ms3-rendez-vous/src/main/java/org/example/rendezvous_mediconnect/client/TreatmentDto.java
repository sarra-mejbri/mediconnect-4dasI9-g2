package org.example.rendezvous_mediconnect.client;

import java.time.LocalDate;

public record TreatmentDto(
        Long id,
        String patientId,
        String medicaments,
        String posologie,
        LocalDate dateDebut,
        LocalDate dateFin,
        String statut
) {}
