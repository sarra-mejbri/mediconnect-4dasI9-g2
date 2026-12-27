import { Component, computed, input } from '@angular/core';

// Affiche un statut technique (EN_ATTENTE, CONFIRMEE...) avec un libelle simple et une couleur
@Component({
  selector: 'app-status-badge',
  imports: [],
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.css',
})
export class StatusBadge {
  statut = input.required<string | null | undefined>();

  private libelles: Record<string, [string, string]> = {
    // [libelle affiche, classe de couleur]
    EN_ATTENTE: ['En attente', 'p-attente'],
    CONFIRMEE: ['Confirmée', 'p-succes'],
    RETIREE: ['Retirée', 'p-succes'],
    ANNULEE: ['Annulée', 'p-neutre'],
    PRELEVEE: ['Prélevée', 'p-info'],
    EN_COURS: ['En cours', 'p-info'],
    TERMINEE: ['Terminée', 'p-succes'],
    RESERVE: ['Réservé', 'p-attente'],
    CONFIRME: ['Confirmé', 'p-succes'],
    ANNULE: ['Annulé', 'p-neutre'],
    HONORE: ['Effectué', 'p-succes'],
    TERMINE: ['Terminé', 'p-succes'],
    PREVUE: ['À prendre', 'p-attente'],
    OUBLIEE: ['Oubliée', 'p-danger'],
    NORMAL: ['Normal', 'p-succes'],
    ANORMAL: ['À surveiller', 'p-attente'],
    CRITIQUE: ['Critique', 'p-danger'],
    FAIBLE: ['Faible', 'p-succes'],
    MOYEN: ['Moyen', 'p-attente'],
    ELEVE: ['Élevé', 'p-danger'],
    INCONNU: ['Inconnu', 'p-neutre'],
    URGENCE: ['Urgence', 'p-danger'],
    PROGRAMMEE: ['Programmée', 'p-info'],
    URGENTE: ['Urgente', 'p-danger'],
    NORMALE: ['Normale', 'p-neutre'],
  };

  private info = computed(() => this.libelles[this.statut() ?? ''] ?? [this.statut() ?? '—', 'p-neutre']);
  libelle = computed(() => this.info()[0]);
  couleur = computed(() => this.info()[1]);
}
