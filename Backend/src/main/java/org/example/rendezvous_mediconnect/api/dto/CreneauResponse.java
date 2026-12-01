package org.example.rendezvous_mediconnect.api.dto;

import java.time.LocalDateTime;

public record CreneauResponse(
        Long id,
        Long medecinId,
        LocalDateTime debut,
        LocalDateTime fin,
        boolean disponible
) {}
