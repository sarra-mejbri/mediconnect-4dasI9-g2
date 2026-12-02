package tn.esprit.hospitalisation.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.hospitalisation.enums.StatutSejour;

import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Sejour {

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime dateDebut;

    private LocalDateTime dateFin;

    @Enumerated(EnumType.STRING)
    private StatutSejour statut;

    @JsonIgnore
    @ManyToOne(optional = false)
    @JoinColumn(name = "admission_id")
    private Admission admission;

    @ManyToOne(optional = false)
    @JoinColumn(name = "chambre_id")
    private Chambre chambre;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    public Long getAdmissionId() {
        return admission == null ? null : admission.getId();
    }
}
