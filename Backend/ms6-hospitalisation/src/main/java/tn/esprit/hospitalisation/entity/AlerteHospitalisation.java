package tn.esprit.hospitalisation.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDateTime;

/** Resultat d'analyse CRITIQUE recu de MS2 : hospitalisation possible, a decider par un medecin. */
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AlerteHospitalisation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant unique de l'evenement : evite d'enregistrer deux fois le meme message */
    @Column(unique = true)
    private String eventId;

    @Column(nullable = false)
    private String patientId;

    private Long demandeId;

    @Column(name = "date_alerte")
    private LocalDateTime date;

    /** Vrai quand le medecin a decide : patient admis, ou alerte ignoree */
    @ColumnDefault("false")
    @Column(nullable = false)
    private boolean traitee;
}
