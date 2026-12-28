import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Creneau, DemandeRendezVous, Medecin, RendezVous as RendezVousModel, StatutRendezVous } from '../../models/rendez-vous';
import { RendezVousService } from '../../services/rendez-vous-service';
import { AuthService } from '../../services/auth-service';
import { messageErreur } from '../../services/erreur';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { PageTitle } from '../../components/page-title/page-title';
import { AnnuaireService } from '../../services/annuaire-service';

@Component({
  selector: 'app-rendez-vous',
  imports: [DatePipe, FormsModule, StatusBadge, PageTitle],
  templateUrl: './rendez-vous.html',
  styleUrl: './rendez-vous.css',
})
export class RendezVous implements OnInit {
  private rendezVousService = inject(RendezVousService);
  auth = inject(AuthService);
  annuaire = inject(AnnuaireService);

  erreur = signal('');
  message = signal('');

  // Recherche de medecins
  medecins = signal<Medecin[]>([]);
  specialite = signal('');
  ville = signal('');
  medecinChoisi = signal<Medecin | null>(null);
  creneaux = signal<Creneau[]>([]);
  creneauxDisponibles = computed(() => this.creneaux().filter((c) => c.disponible));
  creneauChoisi = signal<Creneau | null>(null);
  motif = signal('');

  // Resultats d'analyse critiques : patients a recevoir rapidement (medecin, admin)
  demandes = signal<DemandeRendezVous[]>([]);

  // Rendez-vous
  rendezVous = signal<RendezVousModel[]>([]);
  mesRendezVous = computed(() =>
    [...this.rendezVous()]
      .filter((r) => !this.auth.isPatient() || r.patientId === this.auth.patientId())
      .sort((a, b) => a.debut.localeCompare(b.debut)),
  );
  aVenir = computed(() => this.mesRendezVous().filter((r) => r.statut === 'RESERVE' || r.statut === 'CONFIRME'));
  passes = computed(() => this.mesRendezVous().filter((r) => r.statut === 'ANNULE' || r.statut === 'HONORE'));
  peutReserver = computed(() => this.auth.isPatient());
  peutGerer = computed(() => this.auth.hasRole('MEDECIN', 'ADMIN'));

  ngOnInit(): void {
    this.rechercher();
    this.chargerRendezVous();
    if (this.peutGerer()) this.chargerDemandes();
  }

  rechercher(): void {
    this.rendezVousService.getMedecins(this.specialite(), this.ville()).subscribe({
      next: (liste) => this.medecins.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  initiales(nom: string): string {
    return this.annuaire.initiales(nom);
  }

  choisirMedecin(medecin: Medecin): void {
    this.medecinChoisi.set(medecin);
    this.creneauChoisi.set(null);
    this.rendezVousService.getCreneaux(medecin.id).subscribe({
      next: (liste) => this.creneaux.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  reserver(): void {
    const creneau = this.creneauChoisi();
    if (!creneau || !this.motif().trim()) return;
    this.rendezVousService.reserver(this.auth.patientId(), creneau.id, this.motif()).subscribe({
      next: () => {
        const medecinNom = this.medecinChoisi()?.nom ?? 'votre médecin';
        this.message.set(`Votre rendez-vous avec ${medecinNom} est réservé.`);
        this.motif.set('');
        this.creneauChoisi.set(null);
        const medecin = this.medecinChoisi();
        if (medecin) this.choisirMedecin(medecin);
        this.chargerRendezVous();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  annuler(rdv: RendezVousModel): void {
    this.rendezVousService.annuler(rdv.id).subscribe({
      next: () => this.chargerRendezVous(),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  changerStatut(rdv: RendezVousModel, statut: StatutRendezVous): void {
    this.rendezVousService.changerStatut(rdv.id, statut).subscribe({
      next: () => this.chargerRendezVous(),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  marquerTraitee(demande: DemandeRendezVous): void {
    this.rendezVousService.marquerDemandeTraitee(demande.id).subscribe({
      next: () => this.chargerDemandes(),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerDemandes(): void {
    this.rendezVousService.getDemandes().subscribe({
      next: (liste) => this.demandes.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerRendezVous(): void {
    this.rendezVousService.getRendezVous().subscribe({
      next: (liste) => this.rendezVous.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
