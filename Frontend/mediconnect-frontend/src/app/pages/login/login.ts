import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../services/auth-service';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  username = signal('');
  password = signal('');
  erreur = signal('');
  chargement = signal(false);
  sessionExpiree = !!this.route.snapshot.queryParams['expiree'];

  voirMotDePasse = signal(false);

  // Comptes de demonstration (mot de passe = identifiant)
  comptes = [
    { libelle: 'Patient', login: 'patient1', icone: 'bi-person' },
    { libelle: 'Médecin', login: 'medecin1', icone: 'bi-heart-pulse' },
    { libelle: 'Pharmacien', login: 'pharmacien1', icone: 'bi-capsule' },
    { libelle: 'Laborantin', login: 'laborantin1', icone: 'bi-droplet-half' },
    { libelle: 'Administrateur', login: 'admin1', icone: 'bi-shield-lock' },
  ];

  choisirCompte(compte: string): void {
    this.username.set(compte);
    this.password.set(compte);
  }

  seConnecter(): void {
    this.erreur.set('');
    this.chargement.set(true);
    this.auth.login(this.username(), this.password()).subscribe({
      next: () => this.router.navigate(['/home']),
      error: () => {
        this.erreur.set("Nom d'utilisateur ou mot de passe incorrect.");
        this.chargement.set(false);
      },
    });
  }
}
