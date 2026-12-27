package tn.esprit.hospitalisation.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.hospitalisation.enums.TypeSortie;

import java.time.LocalDateTime;

/** creneauId (optionnel) : creneau MS3 a reserver pour le rendez-vous de suivi */
public record SortieRequest(LocalDateTime dateSortie, String observation, @NotNull TypeSortie type, Long creneauId) {
}
