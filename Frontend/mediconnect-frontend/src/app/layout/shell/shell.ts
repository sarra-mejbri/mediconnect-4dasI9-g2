import { Component, computed, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../services/auth-service';
import { AnnuaireService } from '../../services/annuaire-service';

interface Lien {
  libelle: string;
  url: string;
  icone: string;
}

// Mise en page de l'application connectee :
// - administrateur : menu lateral
// - autres utilisateurs : barre simple + fond illustre
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe],
  templateUrl: './shell.html',
  styleUrl: './shell.css',
})
export class Shell {
  auth = inject(AuthService);
  private annuaire = inject(AnnuaireService);

  aujourdhui = new Date();
  initiales = computed(() => this.annuaire.initiales(this.auth.prenom() || this.auth.username()));

  annee = new Date().getFullYear();

  // Menu du header (utilisateurs) : liens utiles selon le role
  private liensUtilisateur: (Lien & { roles: string[] })[] = [
    { libelle: 'Médicaments', url: '/medicaments', icone: 'bi-capsule', roles: ['PATIENT'] },
    { libelle: 'Rendez-vous', url: '/rendez-vous', icone: 'bi-calendar2-week', roles: ['PATIENT', 'MEDECIN'] },
    { libelle: 'Traitements', url: '/traitements', icone: 'bi-clipboard2-pulse', roles: ['PATIENT', 'MEDECIN'] },
    { libelle: 'Résultats', url: '/analyses', icone: 'bi-droplet-half', roles: ['PATIENT'] },
    { libelle: 'Séjours', url: '/hospitalisation', icone: 'bi-building', roles: ['PATIENT'] },
    { libelle: 'Analyses', url: '/analyses', icone: 'bi-droplet-half', roles: ['MEDECIN', 'LABORANTIN'] },
    { libelle: 'Stock', url: '/medicaments', icone: 'bi-box-seam', roles: ['PHARMACIEN'] },
    { libelle: 'Hospitalisation', url: '/hospitalisation', icone: 'bi-building', roles: ['MEDECIN'] },
    { libelle: 'Prévisions', url: '/predictions', icone: 'bi-graph-up-arrow', roles: ['MEDECIN', 'PHARMACIEN'] },
    { libelle: 'Gardes', url: '/gardes', icone: 'bi-hospital', roles: ['PATIENT', 'PHARMACIEN', 'LABORANTIN'] },
  ];
  menu = computed(() => this.liensUtilisateur.filter((l) => this.auth.hasRole(...l.roles)));

  liensAdmin: Lien[] = [
    { libelle: 'Tableau de bord', url: '/home', icone: 'bi-grid-1x2' },
    { libelle: 'Médicaments', url: '/medicaments', icone: 'bi-capsule' },
    { libelle: 'Analyses', url: '/analyses', icone: 'bi-droplet-half' },
    { libelle: 'Rendez-vous', url: '/rendez-vous', icone: 'bi-calendar2-week' },
    { libelle: 'Traitements', url: '/traitements', icone: 'bi-clipboard2-pulse' },
    { libelle: 'Gardes et urgences', url: '/gardes', icone: 'bi-hospital' },
    { libelle: 'Hospitalisation', url: '/hospitalisation', icone: 'bi-building' },
    { libelle: 'Prévisions', url: '/predictions', icone: 'bi-graph-up-arrow' },
  ];
}
