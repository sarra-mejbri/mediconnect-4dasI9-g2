package com.mediconnect.ms2.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mediconnect.ms2.enums.Interpretation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

/** Resultat d'une analyse : au plus un resultat par analyse. */
@Entity
@Table(name = "resultat")
@Schema(description = "Resultat (Analyse 1 --- 0..1 Resultat)")
public class Resultat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    private Long id;

    /** Valeurs mesurees, stockees en JSON (jsonb sous PostgreSQL) */
    @NotEmpty(message = "Les valeurs sont obligatoires")
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    @Schema(example = "{\"glycemie\": 1.05}")
    private Map<String, Object> valeurs;

    @Size(max = 20)
    @Column(length = 20)
    @Schema(example = "g/L")
    private String unite;

    @NotNull(message = "L'interpretation est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Schema(example = "NORMAL")
    private Interpretation interpretation;

    @Schema(example = "2026-12-10T15:00:00", description = "Date du jour si absente")
    private LocalDateTime dateResultat;

    /** Analyse 1 --- 0..1 Resultat (unique : une analyse a au plus un resultat) */
    @JsonIgnore
    @OneToOne(optional = false)
    @JoinColumn(name = "analyse_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Analyse analyse;

    public Resultat() {
    }

    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    public Long getAnalyseId() {
        return analyse == null ? null : analyse.getId();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Map<String, Object> getValeurs() { return valeurs; }
    public void setValeurs(Map<String, Object> valeurs) { this.valeurs = valeurs; }

    public String getUnite() { return unite; }
    public void setUnite(String unite) { this.unite = unite; }

    public Interpretation getInterpretation() { return interpretation; }
    public void setInterpretation(Interpretation interpretation) { this.interpretation = interpretation; }

    public LocalDateTime getDateResultat() { return dateResultat; }
    public void setDateResultat(LocalDateTime dateResultat) { this.dateResultat = dateResultat; }

    public Analyse getAnalyse() { return analyse; }
    public void setAnalyse(Analyse analyse) { this.analyse = analyse; }
}
