import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, KeyValuePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Analyse, DemandeAnalyse, Interpretation, Laboratoire, Resultat } from '../../models/analyse';
import { AnalyseService } from '../../services/analyse-service';
import { AuthService } from '../../services/auth-service';
import { messageErreur } from '../../services/erreur';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { PageTitle } from '../../components/page-title/page-title';
import { AnnuaireService } from '../../services/annuaire-service';

@Component({
  selector: 'app-analyses',
  imports: [DatePipe, KeyValuePipe, FormsModule, StatusBadge, PageTitle],
  templateUrl: './analyses.html',
  styleUrl: './analyses.css',
})
export class Analyses implements OnInit {
  private analyseService = inject(AnalyseService);
  auth = inject(AuthService);
  annuaire = inject(AnnuaireService);

  erreur = signal('');
  message = signal('');

  demandes = signal<DemandeAnalyse[]>([]);
  laboratoires = signal<Laboratoire[]>([]);
  filtreStatut = signal('');
  statuts = [
    { code: 'EN_ATTENTE', libelle: 'En attente' },
    { code: 'PRELEVEE', libelle: 'Prélevées' },
    { code: 'EN_COURS', libelle: 'En cours' },
    { code: 'TERMINEE', libelle: 'Terminées' },
  ];

  demandesFiltrees = computed(() =>
    this.demandes().filter((d) => !this.filtreStatut() || d.statut === this.filtreStatut()),
  );

  demandeChoisie = signal<DemandeAnalyse | null>(null);
  analyses = signal<Analyse[]>([]);
  resultats = signal<Record<number, Resultat | null>>({});

  // Saisie d'un resultat (laborantin / admin)
  peutSaisir = computed(() => this.auth.hasRole('LABORANTIN', 'ADMIN'));
  analyseEnSaisie = signal<Analyse | null>(null);
  parametre = signal('');
  valeur = signal('');
  unite = signal('');
  interpretation = signal<Interpretation>('NORMAL');

  ngOnInit(): void {
    const patientId = this.auth.isPatient() ? this.auth.patientId() : undefined;
    this.analyseService.getDemandes(patientId).subscribe({
      next: (liste) => this.demandes.set(liste.sort((a, b) => b.datePrelevement.localeCompare(a.datePrelevement))),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    this.analyseService.getLaboratoires().subscribe({
      next: (liste) => this.laboratoires.set(liste),
      error: () => this.laboratoires.set([]),
    });
  }

  choisirDemande(demande: DemandeAnalyse): void {
    if (this.demandeChoisie()?.id === demande.id) {
      this.demandeChoisie.set(null);
      return;
    }
    this.demandeChoisie.set(demande);
    this.analyseEnSaisie.set(null);
    this.resultats.set({});
    this.analyseService.getAnalyses(demande.id).subscribe({
      next: (liste) => {
        this.analyses.set(liste);
        liste.forEach((a) => this.chargerResultat(a.id));
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  ouvrirSaisie(analyse: Analyse): void {
    this.analyseEnSaisie.set(analyse);
    this.parametre.set(analyse.type);
    this.valeur.set('');
    this.unite.set('');
    this.interpretation.set('NORMAL');
  }

  enregistrerResultat(): void {
    const analyse = this.analyseEnSaisie();
    if (!analyse || !this.parametre() || !this.valeur()) return;
    const resultat: Resultat = {
      valeurs: { [this.parametre()]: this.valeur() },
      unite: this.unite(),
      interpretation: this.interpretation(),
    };
    this.analyseService.ajouterResultat(analyse.id, resultat).subscribe({
      next: () => {
        this.message.set(`Le résultat « ${analyse.type} » est enregistré.`);
        this.analyseEnSaisie.set(null);
        this.chargerResultat(analyse.id);
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerResultat(analyseId: number): void {
    this.analyseService.getResultat(analyseId).subscribe({
      next: (r) => this.resultats.update((m) => ({ ...m, [analyseId]: r })),
      error: () => this.resultats.update((m) => ({ ...m, [analyseId]: null })), // 404 = pas encore de resultat
    });
  }
}
