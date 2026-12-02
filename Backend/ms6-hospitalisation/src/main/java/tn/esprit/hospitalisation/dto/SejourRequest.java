package tn.esprit.hospitalisation.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record SejourRequest(@NotNull Long chambreId, LocalDateTime dateDebut) {
}
