import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Traitement } from '../../models/traitement';
import { TraitementService } from '../../services/traitement-service';
import { AuthService } from '../../services/auth-service';
import { aujourdhui, messageErreur } from '../../services/erreur';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { PageTitle } from '../../components/page-title/page-title';
import { AnnuaireService } from '../../services/annuaire-service';

@Component({
  selector: 'app-traitement-list',
  imports: [DatePipe, FormsModule, RouterLink, StatusBadge, PageTitle],
  templateUrl: './traitement-list.html',
  styleUrl: './traitement-list.css',
})
export class TraitementList implements OnInit {
  private traitementService = inject(TraitementService);
  auth = inject(AuthService);
  annuaire = inject(AnnuaireService);

  erreur = signal('');
  traitements = signal<Traitement[]>([]);
  filtrePatient = signal(''); // code patient choisi dans la liste ('' = tous)

  traitementsFiltres = computed(() =>
    this.traitements()
      .filter((t) => !this.filtrePatient() || t.patientId === this.filtrePatient())
      .sort((a, b) => b.dateDebut.localeCompare(a.dateDebut)),
  );
  enCours = computed(() => this.traitementsFiltres().filter((t) => t.statut === 'EN_COURS'));
  autres = computed(() => this.traitementsFiltres().filter((t) => t.statut !== 'EN_COURS'));

  // Creation (MEDECIN / ADMIN uniquement : regle @PreAuthorize de MS4)
  peutCreer = computed(() => this.auth.hasRole('MEDECIN', 'ADMIN'));
  formulaireOuvert = signal(false);
  nouveau: Traitement = this.traitementVide();

  // Meme regle que MS4 (409) verifiee avant l'envoi : fin avant debut
  datesIncoherentes(): boolean {
    return !!this.nouveau.dateFin && !!this.nouveau.dateDebut && this.nouveau.dateFin < this.nouveau.dateDebut;
  }

  ngOnInit(): void {
    this.charger();
  }

  creer(): void {
    if (this.datesIncoherentes()) return;
    this.erreur.set('');
    this.traitementService.creerTraitement(this.nouveau).subscribe({
      next: () => {
        this.formulaireOuvert.set(false);
        this.nouveau = this.traitementVide();
        this.charger();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private charger(): void {
    const patientId = this.auth.isPatient() ? this.auth.patientId() : undefined;
    this.traitementService.getTraitements(patientId).subscribe({
      next: (liste) => this.traitements.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private traitementVide(): Traitement {
    return { patientId: '', medecinId: this.auth.medecinId(), dateDebut: aujourdhui(), dateFin: null };
  }
}
