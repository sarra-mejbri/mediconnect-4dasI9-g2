package org.example.rendezvous_mediconnect.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Demande prioritaire creee quand MS2 publie un resultat CRITIQUE. */
@Entity
@Table(name = "demandes_rendez_vous")
public class DemandeRendezVous {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String patientId;

    private Long demandeAnalyseId;

    @Column(nullable = false, length = 1000)
    private String motif;

    @Column(nullable = false)
    private LocalDateTime date;

    @Column(nullable = false)
    private boolean prioritaire = true;

    @Column(unique = true)
    private String eventId;

    protected DemandeRendezVous() {}

    public DemandeRendezVous(String patientId, Long demandeAnalyseId, String motif,
                             LocalDateTime date, String eventId) {
        this.patientId = patientId;
        this.demandeAnalyseId = demandeAnalyseId;
        this.motif = motif;
        this.date = date;
        this.prioritaire = true;
        this.eventId = eventId;
    }

    public Long getId() { return id; }
    public String getPatientId() { return patientId; }
    public Long getDemandeAnalyseId() { return demandeAnalyseId; }
    public String getMotif() { return motif; }
    public LocalDateTime getDate() { return date; }
    public boolean isPrioritaire() { return prioritaire; }
    public String getEventId() { return eventId; }
}
