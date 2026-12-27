package tn.esprit.hospitalisation.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import tn.esprit.hospitalisation.enums.StatutRendezVous;
import tn.esprit.hospitalisation.enums.TypeSortie;

import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Sortie {

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime dateSortie;

    private String observation;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TypeSortie type;

    /** Rendez-vous de suivi reserve dans MS3 (null = pas encore reserve) */
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long rendezVousId;

    @JsonIgnore
    @OneToOne(optional = false)
    @JoinColumn(name = "admission_id", unique = true)
    private Admission admission;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    public StatutRendezVous getStatutRendezVous() {
        return rendezVousId == null ? StatutRendezVous.A_PLANIFIER : StatutRendezVous.PLANIFIE;
    }

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    public Long getAdmissionId() {
        return admission == null ? null : admission.getId();
    }
}
