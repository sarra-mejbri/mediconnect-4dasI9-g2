import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Prescription, Prise, StatutPrise, StatutTraitement, Traitement } from '../../models/traitement';
import { Medicament } from '../../models/medicament';
import { TraitementService } from '../../services/traitement-service';
import { MedicamentService } from '../../services/medicament-service';
import { AuthService } from '../../services/auth-service';
import { aujourdhui, maintenantLocal, messageErreur } from '../../services/erreur';
import { PageTitle } from '../../components/page-title/page-title';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { AnnuaireService } from '../../services/annuaire-service';

@Component({
  selector: 'app-detail-traitement',
  imports: [DatePipe, FormsModule, StatusBadge, PageTitle],
  templateUrl: './detail-traitement.html',
  styleUrl: './detail-traitement.css',
})
export class DetailTraitement implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private traitementService = inject(TraitementService);
  private medicamentService = inject(MedicamentService);
  auth = inject(AuthService);
  annuaire = inject(AnnuaireService);

  // 1- recuperer l'id dans l'URL /traitements/:id
  id = Number(this.route.snapshot.params['id']);

  erreur = signal('');
  message = signal('');
  traitement = signal<Traitement | null>(null);
  prescriptions = signal<Prescription[]>([]);
  prises = signal<Record<number, Prise[]>>({});

  estMedecin = computed(() => this.auth.hasRole('MEDECIN', 'ADMIN'));
  peutModifierPrise = computed(() => this.auth.hasRole('PATIENT', 'MEDECIN', 'ADMIN'));

  // Observance calculee sur toutes les prises du traitement
  statistiques = computed(() => {
    const toutes = Object.values(this.prises()).flat();
    const confirmees = toutes.filter((p) => p.statut === 'CONFIRMEE').length;
    const oubliees = toutes.filter((p) => p.statut === 'OUBLIEE').length;
    const faites = confirmees + oubliees;
    return { total: toutes.length, confirmees, oubliees, taux: faites ? Math.round((confirmees / faites) * 100) : null };
  });

  // Historique deplie pour une prescription
  historiqueOuvert = signal<number | null>(null);

  // Memes regles que MS4 : boutons seulement si le traitement est EN_COURS (regle C),
  // la prise encore PREVUE (regle D) et son heure dans moins d'1 h (regle B)
  peutAgirSur(prise: Prise): boolean {
    if (prise.statut !== 'PREVUE' || !this.peutModifierPrise()) return false;
    if (this.traitement()?.statut !== 'EN_COURS') return false;
    const dansUneHeure = new Date(Date.now() + 60 * 60 * 1000);
    return new Date(prise.datePrevue) <= dansUneHeure;
  }

  // Prises du jour, a venir (3 prochaines) et passees, pour une prescription
  priseDuJour(prescriptionId: number): Prise[] {
    return (this.prises()[prescriptionId] ?? []).filter((p) => p.datePrevue.startsWith(aujourdhui()));
  }

  prochaines(prescriptionId: number): Prise[] {
    const jour = aujourdhui();
    return (this.prises()[prescriptionId] ?? [])
      .filter((p) => p.datePrevue.substring(0, 10) > jour)
      .slice(0, 3);
  }

  passees(prescriptionId: number): Prise[] {
    return (this.prises()[prescriptionId] ?? [])
      .filter((p) => p.datePrevue.substring(0, 10) < aujourdhui())
      .reverse();
  }

  // Formulaires medecin
  medicaments = signal<Medicament[]>([]);
  nouvellePrescription: Prescription = this.prescriptionVide();

  retour(): void {
    this.router.navigate(['/traitements']);
  }

  ngOnInit(): void {
    this.traitementService.getTraitement(this.id).subscribe({
      next: (t) => this.traitement.set(t),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    this.chargerPrescriptions();
    if (this.estMedecin()) {
      this.medicamentService.getMedicaments().subscribe({
        next: (liste) => this.medicaments.set(liste),
        error: () => this.medicaments.set([]),
      });
    }
  }

  // CONFIRMEE / OUBLIEE : MS4 publie l'evenement dans RabbitMQ -> MS7 (observance)
  marquerPrise(prescriptionId: number, prise: Prise, statut: StatutPrise): void {
    const maj: Prise = { ...prise, statut, datePrise: statut === 'CONFIRMEE' ? maintenantLocal() : null };
    this.traitementService.modifierPrise(maj).subscribe({
      next: () => {
        this.message.set(statut === 'CONFIRMEE' ? 'Prise enregistrée, merci !' : 'Prise notée comme oubliée.');
        this.chargerPrises(prescriptionId);
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  ajouterPrescription(): void {
    // Le nombre de prises par jour = nombre d'heures saisies
    const heures = this.nouvellePrescription.heuresPrise.split(',').filter((h) => h.trim().length > 0);
    this.nouvellePrescription.frequenceParJour = Math.max(1, heures.length);
    this.traitementService.ajouterPrescription(this.id, this.nouvellePrescription).subscribe({
      next: () => {
        this.message.set('Médicament ajouté : les prises sont planifiées automatiquement chaque jour du traitement.');
        this.nouvellePrescription = this.prescriptionVide();
        this.chargerPrescriptions();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  changerStatutTraitement(statut: StatutTraitement): void {
    const t = this.traitement();
    if (!t) return;
    this.traitementService.modifierTraitement(this.id, { ...t, statut }).subscribe({
      next: (maj) => this.traitement.set(maj),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerPrescriptions(): void {
    this.traitementService.getPrescriptions(this.id).subscribe({
      next: (liste) => {
        this.prescriptions.set(liste);
        liste.forEach((p) => this.chargerPrises(p.id!));
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerPrises(prescriptionId: number): void {
    this.traitementService.getPrises(prescriptionId).subscribe({
      next: (liste) =>
        this.prises.update((m) => ({
          ...m,
          [prescriptionId]: liste.sort((a, b) => a.datePrevue.localeCompare(b.datePrevue)),
        })),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private prescriptionVide(): Prescription {
    return { medicamentId: 0, posologie: '', frequenceParJour: 1, heuresPrise: '08:00' };
  }
}
