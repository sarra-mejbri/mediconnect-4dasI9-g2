package com.mediconnect.medicaments.dto;

/** Champs utiles de la reponse de MS7 (une prevision par pharmacie) ; risqueRupture : FAIBLE, MOYEN, ELEVE ou INCONNU */
public record PrevisionDTO(Long pharmacieId, Long medicamentId, Double demandePrevue, String risqueRupture) {
}
