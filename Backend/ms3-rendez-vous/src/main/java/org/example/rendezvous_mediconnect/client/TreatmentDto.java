package org.example.rendezvous_mediconnect.client;

import java.time.LocalDate;

/** Aligne sur TraitementResponse de MS4. */
public record TreatmentDto(
        Long id,
        String patientId,
        String medecinId,
        LocalDate dateDebut,
        LocalDate dateFin,
        String statut
) {}
