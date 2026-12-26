import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe, KeyValuePipe, PercentPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  Observance,
  PrevisionChambres,
  PrevisionMedicament,
  Reapprovisionnement,
} from '../../models/prediction';
import { Medicament, Pharmacie } from '../../models/medicament';
import { PredictionService } from '../../services/prediction-service';
import { MedicamentService } from '../../services/medicament-service';
import { AuthService } from '../../services/auth-service';
import { messageErreur } from '../../services/erreur';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { PageTitle } from '../../components/page-title/page-title';
import { AnnuaireService } from '../../services/annuaire-service';

type Onglet = 'ruptures' | 'reappro' | 'chambres' | 'observance';

@Component({
  selector: 'app-predictions',
  imports: [DatePipe, DecimalPipe, KeyValuePipe, PercentPipe, FormsModule, StatusBadge, PageTitle],
  templateUrl: './predictions.html',
  styleUrl: './predictions.css',
})
export class Predictions implements OnInit {
  private predictionService = inject(PredictionService);
  private medicamentService = inject(MedicamentService);
  auth = inject(AuthService);
  annuaire = inject(AnnuaireService);

  onglet = signal<Onglet>(this.auth.hasRole('PHARMACIEN') || this.auth.estAdmin() ? 'ruptures' : 'chambres');
  erreur = signal('');
  message = signal('');
  chargement = signal(false);

  // Noms venant de MS1 (MS7 ne manipule que des identifiants)
  medicaments = signal<Medicament[]>([]);
  pharmacies = signal<Pharmacie[]>([]);

  // Risque de rupture
  previsions = signal<PrevisionMedicament[]>([]);
  filtreRisque = signal('');
  private ordreRisque: Record<string, number> = { ELEVE: 0, MOYEN: 1, FAIBLE: 2, INCONNU: 3 };
  previsionsFiltrees = computed(() =>
    this.previsions()
      .filter((p) => !this.filtreRisque() || p.risqueRupture === this.filtreRisque())
      .sort((a, b) => this.ordreRisque[a.risqueRupture] - this.ordreRisque[b.risqueRupture]),
  );
  afficherInconnus = signal(false);
  compte = computed(() => {
    const c: Record<string, number> = { ELEVE: 0, MOYEN: 0, FAIBLE: 0, INCONNU: 0 };
    this.previsions().forEach((p) => c[p.risqueRupture]++);
    return c;
  });
  lignesRupture = computed(() =>
    this.previsionsFiltrees().filter((p) => this.afficherInconnus() || p.risqueRupture !== 'INCONNU'),
  );
  nbRisqueEleve = computed(() => this.previsions().filter((p) => p.risqueRupture === 'ELEVE').length);

  // Reapprovisionnement
  pharmacieReappro = signal<number | null>(null);
  reappro = signal<Reapprovisionnement[]>([]);

  // Chambres
  chambres = signal<PrevisionChambres | null>(null);
  pic = computed(() => Math.max(0, ...(this.chambres()?.jours ?? []).map((j) => j.tauxOccupation)));

  // Observance
  patientObservance = signal('P001');
  observance = signal<Observance | null>(null);

  ngOnInit(): void {
    this.medicamentService.getMedicaments().subscribe({ next: (l) => this.medicaments.set(l), error: () => {} });
    this.medicamentService.getPharmacies().subscribe({ next: (l) => this.pharmacies.set(l), error: () => {} });
    this.chargerTout();
  }

  chargerTout(): void {
    this.predictionService.getPrevisionsMedicaments().subscribe({
      next: (liste) => this.previsions.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    this.predictionService.getPrevisionChambres(7).subscribe({
      next: (c) => this.chambres.set(c),
      error: () => this.chambres.set(null),
    });
    if (this.pharmacieReappro()) this.chargerReappro();
    this.chargerObservance();
  }

  chargerReappro(): void {
    const id = this.pharmacieReappro();
    if (!id) return;
    this.predictionService.getReapprovisionnement(id).subscribe({
      next: (liste) => this.reappro.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  chargerObservance(): void {
    if (!this.patientObservance().trim()) return;
    this.predictionService.getObservance(this.patientObservance().trim()).subscribe({
      next: (o) => this.observance.set(o),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  // ADMIN : genere un historique de demonstration et reentraine les modeles de MS7
  genererDemo(): void {
    this.chargement.set(true);
    this.predictionService.genererDemo(90).subscribe({
      next: () => {
        this.chargement.set(false);
        this.message.set('Historique de démonstration généré, les prévisions sont à jour.');
        this.chargerTout();
      },
      error: (e) => {
        this.chargement.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  nomMedicament(id: number): string {
    return this.medicaments().find((m) => m.id === id)?.nom ?? `Médicament #${id}`;
  }

  nomPharmacie(id: number): string {
    return this.pharmacies().find((p) => p.id === id)?.nom ?? `Pharmacie #${id}`;
  }

  // Garde l'ordre des heures renvoye par MS7 (keyvalue trie par defaut)
  ordreOriginal = (): number => 0;

  arrondi(valeur: number): number {
    return Math.round(valeur);
  }

  couleurBaton(taux: number): string {
    return taux >= 90 ? 'sature' : taux >= 80 ? 'charge' : 'normal';
  }

  couleurTaux(taux: number): string {
    return taux >= 90 ? 'bg-danger' : taux >= 70 ? 'bg-warning' : 'bg-success';
  }
}
