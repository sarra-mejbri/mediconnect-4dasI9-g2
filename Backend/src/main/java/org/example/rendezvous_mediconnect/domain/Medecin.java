package org.example.rendezvous_mediconnect.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "medecins")
public class Medecin {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String userId;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String specialite;

    @Column(nullable = false)
    private String ville;

    @Version
    private Long version;

    @OneToMany(mappedBy = "medecin")
    private List<Creneau> creneaux = new ArrayList<>();

    protected Medecin() {}

    public Medecin(String userId, String nom, String specialite, String ville) {
        this.userId = userId;
        this.nom = nom;
        this.specialite = specialite;
        this.ville = ville;
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public String getNom() { return nom; }
    public String getSpecialite() { return specialite; }
    public String getVille() { return ville; }
    public List<Creneau> getCreneaux() { return creneaux; }

    public void update(String userId, String nom, String specialite, String ville) {
        this.userId = userId;
        this.nom = nom;
        this.specialite = specialite;
        this.ville = ville;
    }
}
