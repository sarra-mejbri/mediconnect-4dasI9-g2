import { Injectable, inject } from '@angular/core';
import Keycloak from 'keycloak-js';

const GATEWAY_CLIENT = 'mediconnect-gateway'; // client Keycloak qui porte les roles (resource_access)

interface Profil {
  preferred_username?: string;
  given_name?: string;
  resource_access?: Record<string, { roles: string[] }>;
}

// Informations de l'utilisateur connecte, lues dans le token Keycloak.
// La connexion se fait sur la page de Keycloak (voir app.config.ts).
@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private keycloak = inject(Keycloak);

  private profil(): Profil {
    return (this.keycloak.tokenParsed ?? {}) as Profil;
  }

  username(): string {
    return this.profil().preferred_username ?? '';
  }

  prenom(): string {
    return this.profil().given_name || this.username();
  }

  roles(): string[] {
    return this.profil().resource_access?.[GATEWAY_CLIENT]?.roles ?? [];
  }

  role(): string {
    return this.estAdmin() ? 'ADMIN' : (this.roles()[0] ?? '');
  }

  // Convention de demo : patient1 -> P001, medecin2 -> M002 (identifiants utilises dans les data.sql)
  patientId(): string {
    return this.identifiant('patient', 'P');
  }

  medecinId(): string {
    return this.identifiant('medecin', 'M') || 'M001';
  }

  getToken(): string | null {
    return this.keycloak.token ?? null;
  }

  isLoggedIn(): boolean {
    return !!this.keycloak.authenticated;
  }

  login(): void {
    this.keycloak.login();
  }

  // Deconnexion Keycloak puis retour sur l'application (donc sur la page de connexion)
  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }

  hasRole(...roles: string[]): boolean {
    return roles.some((r) => this.roles().includes(r));
  }

  estAdmin(): boolean {
    return this.hasRole('ADMIN');
  }

  isPatient(): boolean {
    return this.hasRole('PATIENT') && !this.estAdmin();
  }

  // Libelle du role pour l'affichage
  libelleRole(): string {
    const libelles: Record<string, string> = {
      PATIENT: 'Patient',
      MEDECIN: 'Médecin',
      PHARMACIEN: 'Pharmacien',
      LABORANTIN: 'Laborantin',
      ADMIN: 'Administrateur',
    };
    return libelles[this.role()] ?? '';
  }

  private identifiant(prefixeUser: string, prefixeId: string): string {
    const match = this.username().match(new RegExp('^' + prefixeUser + '(\\d+)$'));
    return match ? prefixeId + match[1].padStart(3, '0') : '';
  }
}
