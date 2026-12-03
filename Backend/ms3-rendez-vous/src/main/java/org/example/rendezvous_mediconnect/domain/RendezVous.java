package org.example.rendezvous_mediconnect.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(name = "rendez_vous")
public class RendezVous {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String patientId;

    @Column(nullable = false, length = 1000)
    private String motif;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutRendezVous statut = StatutRendezVous.RESERVE;

    @Column(nullable = false)
    private LocalDateTime creeLe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creneau_id", nullable = false)
    private Creneau creneau;

    @Version
    private Long version;

    protected RendezVous() {}

    public RendezVous(String patientId, String motif, LocalDateTime creeLe, Creneau creneau) {
        this.patientId = patientId;
        this.motif = motif;
        this.creeLe = creeLe;
        this.creneau = creneau;
        this.statut = StatutRendezVous.RESERVE;
    }

    public Long getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getMotif() { return motif; }
    public StatutRendezVous getStatut() { return statut; }
    public LocalDateTime getCreeLe() { return creeLe; }
    public Creneau getCreneau() { return creneau; }

    public void updateMotif(String motif) { this.motif = motif; }
    public void setStatut(StatutRendezVous statut) { this.statut = statut; }
}
