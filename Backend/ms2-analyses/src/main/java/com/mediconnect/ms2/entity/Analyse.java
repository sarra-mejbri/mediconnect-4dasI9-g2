package com.mediconnect.ms2.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** Une analyse precise d'une demande (ex. glycemie, NFS). */
@Entity
@Table(name = "analyses")
@Schema(description = "Analyse (DemandeAnalyse 1 --- 1..* Analyse)")
public class Analyse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    private Long id;

    @NotBlank(message = "Le type est obligatoire")
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    @Schema(example = "Glycemie a jeun")
    private String type;

    @Size(max = 255)
    @Schema(example = "Dosage du glucose sanguin")
    private String description;

    /** DemandeAnalyse 1 --- 1..* Analyse (supprimee avec sa demande) */
    @JsonIgnore
    @ManyToOne(optional = false)
    @JoinColumn(name = "demande_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private DemandeAnalyse demande;

    public Analyse() {
    }

    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    public Long getDemandeId() {
        return demande == null ? null : demande.getId();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public DemandeAnalyse getDemande() { return demande; }
    public void setDemande(DemandeAnalyse demande) { this.demande = demande; }
}
