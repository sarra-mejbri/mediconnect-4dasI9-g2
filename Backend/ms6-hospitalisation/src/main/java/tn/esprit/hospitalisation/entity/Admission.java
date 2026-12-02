package tn.esprit.hospitalisation.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.enums.TypeAdmission;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Admission {

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String patientId;

    @NotBlank
    private String medecinId;

    private LocalDateTime dateAdmission;

    private String motif;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TypeAdmission type;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    @Enumerated(EnumType.STRING)
    private StatutSejour statut;

    @JsonIgnore
    @OneToMany(mappedBy = "admission", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Sejour> sejours = new ArrayList<>();

    @JsonIgnore
    @OneToOne(mappedBy = "admission", cascade = CascadeType.ALL, orphanRemoval = true)
    private Sortie sortie;
}
