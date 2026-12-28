package org.example.rendezvous_mediconnect.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDateTime;

/** Demande de rendez-vous prioritaire, creee quand un resultat d'analyse est CRITIQUE. */
@Entity
@Table(name = "demandes_rendez_vous")
public class DemandeRendezVous {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant du message RabbitMQ : evite d'enregistrer deux fois la meme demande */
    @Column(unique = true)
    private String eventId;

    @Column(nullable = false)
    private String patientId;

    private Long demandeAnalyseId;

    @Column(nullable = false)
    private String motif;

    @Column(nullable = false)
    private boolean prioritaire = true;

    /** Vrai quand un medecin s'est occupe du patient : la demande quitte la liste mais reste en base */
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean traitee = false;

    @Column(name = "date_demande", nullable = false)
    private LocalDateTime date;

    protected DemandeRendezVous() {}

    public DemandeRendezVous(String eventId, String patientId, Long demandeAnalyseId, String motif, LocalDateTime date) {
        this.eventId = eventId;
        this.patientId = patientId;
        this.demandeAnalyseId = demandeAnalyseId;
        this.motif = motif;
        this.date = date;
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getPatientId() { return patientId; }
    public Long getDemandeAnalyseId() { return demandeAnalyseId; }
    public String getMotif() { return motif; }
    public boolean isPrioritaire() { return prioritaire; }
    public boolean isTraitee() { return traitee; }
    public LocalDateTime getDate() { return date; }

    public void marquerTraitee() { this.traitee = true; }
}
