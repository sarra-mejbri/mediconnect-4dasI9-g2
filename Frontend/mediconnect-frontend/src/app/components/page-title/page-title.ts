import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth-service';

// En-tete commun des pages : icone, titre, phrase d'aide
@Component({
  selector: 'app-page-title',
  imports: [RouterLink],
  templateUrl: './page-title.html',
  styleUrl: './page-title.css',
})
export class PageTitle {
  auth = inject(AuthService);
  titre = input.required<string>();
  sousTitre = input('');
  icone = input('bi-grid');
  couleur = input('ic-bleu');
  // Bouton retour (par defaut : accueil)
  retourUrl = input('/home');
  retourLibelle = input('Accueil');
}
