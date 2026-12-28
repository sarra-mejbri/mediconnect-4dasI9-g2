package com.mediconnect.ms2.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mediconnect.ms2.enums.Priorite;
import com.mediconnect.ms2.enums.StatutDemande;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** Demande d'analyse : un medecin demande des analyses pour un patient, dans un laboratoire. */
@Entity
@Table(name = "demande_analyse")
@Schema(description = "Demande d'analyse (Laboratoire 1 --- 0..* DemandeAnalyse)")
public class DemandeAnalyse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    private Long id;

    @NotBlank(message = "Le patient est obligatoire")
    @Column(nullable = false, length = 50)
    @Schema(example = "P001")
    private String patientId;

    @NotBlank(message = "Le medecin est obligatoire")
    @Column(nullable = false, length = 50)
    @Schema(example = "M001")
    private String medecinId;

    @NotNull(message = "La date de prelevement est obligatoire")
    @Column(nullable = false)
    @Schema(example = "2026-12-10T08:30:00")
    private LocalDateTime datePrelevement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Schema(example = "NORMALE", description = "NORMALE par defaut")
    private Priorite priorite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Schema(example = "EN_ATTENTE", description = "EN_ATTENTE par defaut")
    private StatutDemande statut;

    /** Laboratoire 1 --- 0..* DemandeAnalyse */
    @JsonIgnore
    @ManyToOne(optional = false)
    @JoinColumn(name = "laboratoire_id", nullable = false)
    private Laboratoire laboratoire;

    /** Evenement RabbitMQ a l'origine de la demande (null si elle est creee par un medecin) */
    @JsonIgnore
    @Column(name = "event_id", length = 64, unique = true)
    private String eventId;

    public DemandeAnalyse() {
    }

    /** Affiche dans le JSON (lecture seule) */
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    public Long getLaboratoireId() {
        return laboratoire == null ? null : laboratoire.getId();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getMedecinId() { return medecinId; }
    public void setMedecinId(String medecinId) { this.medecinId = medecinId; }

    public LocalDateTime getDatePrelevement() { return datePrelevement; }
    public void setDatePrelevement(LocalDateTime datePrelevement) { this.datePrelevement = datePrelevement; }

    public Priorite getPriorite() { return priorite; }
    public void setPriorite(Priorite priorite) { this.priorite = priorite; }

    public StatutDemande getStatut() { return statut; }
    public void setStatut(StatutDemande statut) { this.statut = statut; }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public Laboratoire getLaboratoire() { return laboratoire; }
    public void setLaboratoire(Laboratoire laboratoire) { this.laboratoire = laboratoire; }
}
