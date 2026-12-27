package com.mediconnect.medicaments.dto;

import com.mediconnect.medicaments.entity.Medicament;
import com.mediconnect.medicaments.entity.Pharmacie;

import java.util.List;

/** Fiche d'un medicament : sa disponibilite dans chaque pharmacie */
public record DisponibiliteDTO(Medicament medicament, List<Ligne> pharmacies) {

    /** demandePrevue et risqueRupture viennent de MS7 : null si MS7 est arrete ou n'a pas de donnees */
    public record Ligne(Long stockId, Pharmacie pharmacie, int quantite, int seuilAlerte,
                        Double demandePrevue, String risqueRupture) {
    }
}
