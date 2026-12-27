package tn.esprit.traitements.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Champs utiles du medicament renvoye par MS1 (GET /api/medications/get/{id}). */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class MedicamentDTO {
    private Long id;
    private String nom;
    private String dosage;
    private String forme;
}
