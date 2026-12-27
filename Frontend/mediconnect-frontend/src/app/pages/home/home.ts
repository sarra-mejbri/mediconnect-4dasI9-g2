import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth-service';
import { AnnuaireService } from '../../services/annuaire-service';
import { TraitementService } from '../../services/traitement-service';
import { MedicamentService } from '../../services/medicament-service';
import { RendezVousService } from '../../services/rendez-vous-service';
import { HospitalisationService } from '../../services/hospitalisation-service';
import { PredictionService } from '../../services/prediction-service';
import { maintenantLocal, messageErreur } from '../../services/erreur';
import { Prise } from '../../models/traitement';
import { Medicament, Pharmacie, Reservation } from '../../models/medicament';
import { RendezVous } from '../../models/rendez-vous';
import { Admission } from '../../models/hospitalisation';
import { PrevisionChambres, PrevisionMedicament } from '../../models/prediction';
import { StatusBadge } from '../../components/status-badge/status-badge';

interface Raccourci {
  titre: string;
  texte: string;
  url: string;
  icone: string;
  couleur: string;
  roles: string[];
}

interface PriseDuJour {
  prise: Prise;
  prescriptionId: number;
  medicament: string;
}

interface Indicateur {
  libelle: string;
  valeur: number | string;
  icone: string;
  couleur: string;
  url: string;
}

@Component({
  selector: 'app-home',
  imports: [RouterLink, DatePipe, StatusBadge],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home implements OnInit {
  auth = inject(AuthService);
  annuaire = inject(AnnuaireService);
  private traitementService = inject(TraitementService);
  private medicamentService = inject(MedicamentService);
  private rendezVousService = inject(RendezVousService);
  private hospitalisationService = inject(HospitalisationService);
  private predictionService = inject(PredictionService);

  // Cartes d'accueil : chaque role voit les actions utiles pour lui
  private raccourcis: Raccourci[] = [
    { titre: 'Trouver un médicament', texte: 'Disponibilité dans les pharmacies', url: '/medicaments', icone: 'bi-capsule', couleur: 'ic-bleu', roles: ['PATIENT'] },
    { titre: 'Prendre rendez-vous', texte: 'Choisissez un médecin et un horaire', url: '/rendez-vous', icone: 'bi-calendar2-plus', couleur: 'ic-vert-eau', roles: ['PATIENT'] },
    { titre: 'Mes traitements', texte: 'Ordonnances et prises', url: '/traitements', icone: 'bi-clipboard2-pulse', couleur: 'ic-violet', roles: ['PATIENT'] },
    { titre: 'Mes résultats', texte: "Résultats d'analyses", url: '/analyses', icone: 'bi-droplet-half', couleur: 'ic-vert', roles: ['PATIENT'] },
    { titre: 'Mes hospitalisations', texte: 'Séjours et chambres', url: '/hospitalisation', icone: 'bi-building', couleur: 'ic-ambre', roles: ['PATIENT'] },
    { titre: 'Pharmacie de garde', texte: 'Ouverte près de chez vous', url: '/gardes', icone: 'bi-shop', couleur: 'ic-corail', roles: ['PATIENT', 'PHARMACIEN', 'LABORANTIN'] },
    { titre: 'Urgences', texte: 'Les services les plus proches', url: '/gardes', icone: 'bi-hospital', couleur: 'ic-rouge', roles: ['PATIENT', 'MEDECIN'] },

    { titre: 'Mes patients', texte: 'Traitements et ordonnances', url: '/traitements', icone: 'bi-people', couleur: 'ic-violet', roles: ['MEDECIN'] },
    { titre: 'Mes rendez-vous', texte: 'Consultations à venir', url: '/rendez-vous', icone: 'bi-calendar2-week', couleur: 'ic-vert-eau', roles: ['MEDECIN'] },
    { titre: 'Hospitalisations', texte: 'Admissions, chambres et sorties', url: '/hospitalisation', icone: 'bi-building', couleur: 'ic-bleu', roles: ['MEDECIN'] },
    { titre: 'Analyses', texte: 'Demandes et résultats', url: '/analyses', icone: 'bi-droplet-half', couleur: 'ic-vert', roles: ['MEDECIN'] },
    { titre: 'Prévisions', texte: 'Occupation des lits et suivi des patients', url: '/predictions', icone: 'bi-graph-up-arrow', couleur: 'ic-ambre', roles: ['MEDECIN'] },

    { titre: 'Mon stock', texte: 'Quantités et alertes', url: '/medicaments', icone: 'bi-box-seam', couleur: 'ic-bleu', roles: ['PHARMACIEN'] },
    { titre: 'Réservations', texte: 'Commandes des patients à préparer', url: '/medicaments', icone: 'bi-bag-check', couleur: 'ic-vert-eau', roles: ['PHARMACIEN'] },
    { titre: 'Risques de rupture', texte: 'Ce qu’il faut commander cette semaine', url: '/predictions', icone: 'bi-exclamation-triangle', couleur: 'ic-ambre', roles: ['PHARMACIEN'] },

    { titre: 'Analyses à réaliser', texte: 'Demandes en attente de résultat', url: '/analyses', icone: 'bi-droplet-half', couleur: 'ic-vert', roles: ['LABORANTIN'] },
  ];

  mesRaccourcis = computed(() => this.raccourcis.filter((r) => this.auth.hasRole(...r.roles)));

  bonjour = computed(() => (new Date().getHours() < 18 ? 'Bonjour' : 'Bonsoir'));
  erreur = signal('');

  // ----- Patient : prises du jour -----
  prises = signal<PriseDuJour[]>([]);
  prochainePrise = computed(() =>
    this.prises()
      .filter((p) => p.prise.statut === 'PREVUE')
      .sort((a, b) => a.prise.datePrevue.localeCompare(b.prise.datePrevue))[0] ?? null,
  );
  priseFaite = signal(false);

  // ----- Administrateur : donnees du tableau de bord -----
  medicaments = signal<Medicament[]>([]);
  pharmacies = signal<Pharmacie[]>([]);
  reservations = signal<Reservation[]>([]);
  rendezVous = signal<RendezVous[]>([]);
  admissions = signal<Admission[]>([]);
  previsions = signal<PrevisionMedicament[]>([]);
  chambres = signal<PrevisionChambres | null>(null);

  reservationsEnAttente = computed(() => this.reservations().filter((r) => r.statut === 'EN_ATTENTE'));
  rdvAVenir = computed(() =>
    this.rendezVous()
      .filter((r) => r.statut === 'RESERVE' || r.statut === 'CONFIRME')
      .sort((a, b) => a.debut.localeCompare(b.debut)),
  );
  ruptures = computed(() =>
    this.previsions()
      .filter((p) => p.risqueRupture === 'ELEVE' || p.risqueRupture === 'MOYEN')
      .sort((a, b) => (b.probabiliteRupture ?? 0) - (a.probabiliteRupture ?? 0)),
  );
  tauxLits = computed(() => {
    const c = this.chambres();
    return c && c.capacite > 0 ? Math.round((c.occupationActuelle / c.capacite) * 100) : null;
  });

  indicateurs = computed<Indicateur[]>(() => [
    { libelle: 'Patients hospitalisés', valeur: this.admissions().length, icone: 'bi-building', couleur: 'ic-violet', url: '/hospitalisation' },
    { libelle: 'Rendez-vous à venir', valeur: this.rdvAVenir().length, icone: 'bi-calendar2-week', couleur: 'ic-vert-eau', url: '/rendez-vous' },
    { libelle: 'Réservations à préparer', valeur: this.reservationsEnAttente().length, icone: 'bi-bag-check', couleur: 'ic-bleu', url: '/medicaments' },
    { libelle: 'Risques de rupture', valeur: this.ruptures().filter((r) => r.risqueRupture === 'ELEVE').length, icone: 'bi-exclamation-triangle', couleur: 'ic-rouge', url: '/predictions' },
  ]);

  nomMedicament(id: number): string {
    return this.medicaments().find((m) => m.id === id)?.nom ?? 'Médicament';
  }

  nomPharmacie(id: number): string {
    return this.pharmacies().find((p) => p.id === id)?.nom ?? 'Pharmacie';
  }

  ngOnInit(): void {
    if (this.auth.isPatient()) this.chargerPrises();
    if (this.auth.estAdmin()) this.chargerIndicateurs();
  }

  confirmerPrise(item: PriseDuJour): void {
    const maj: Prise = { ...item.prise, statut: 'CONFIRMEE', datePrise: maintenantLocal() };
    this.traitementService.modifierPrise(maj).subscribe({
      next: () => {
        this.priseFaite.set(true);
        this.prises.update((liste) => liste.map((p) => (p.prise.id === item.prise.id ? { ...p, prise: maj } : p)));
        setTimeout(() => this.priseFaite.set(false), 3000);
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerPrises(): void {
    this.traitementService.getTraitements(this.auth.patientId()).subscribe({
      next: (traitements) =>
        traitements
          .filter((t) => t.statut === 'EN_COURS')
          .forEach((t) =>
            this.traitementService.getPrescriptions(t.id!).subscribe({
              next: (prescriptions) =>
                prescriptions.forEach((presc) =>
                  this.traitementService.getPrises(presc.id!).subscribe({
                    next: (liste) =>
                      this.prises.update((tout) => [
                        ...tout,
                        ...liste.map((prise) => ({
                          prise,
                          prescriptionId: presc.id!,
                          medicament: presc.medicament
                            ? `${presc.medicament.nom} ${presc.medicament.dosage}`
                            : 'Votre médicament',
                        })),
                      ]),
                  }),
                ),
            }),
          ),
      error: () => this.prises.set([]),
    });
  }

  private chargerIndicateurs(): void {
    this.medicamentService.getMedicaments().subscribe({ next: (l) => this.medicaments.set(l), error: () => {} });
    this.medicamentService.getPharmacies().subscribe({ next: (l) => this.pharmacies.set(l), error: () => {} });
    this.medicamentService.getReservations().subscribe({ next: (l) => this.reservations.set(l), error: () => {} });
    this.rendezVousService.getRendezVous().subscribe({ next: (l) => this.rendezVous.set(l), error: () => {} });
    this.hospitalisationService.getAdmissions(undefined, 'EN_COURS').subscribe({ next: (l) => this.admissions.set(l), error: () => {} });
    this.predictionService.getPrevisionsMedicaments().subscribe({ next: (l) => this.previsions.set(l), error: () => {} });
    this.predictionService.getPrevisionChambres(7).subscribe({ next: (c) => this.chambres.set(c), error: () => {} });
  }

  estAujourdhui(date: string): boolean {
    return date.substring(0, 10) === maintenantLocal().substring(0, 10);
  }
}
