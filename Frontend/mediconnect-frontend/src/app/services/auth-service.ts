import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, map, tap } from 'rxjs';

// Meme requete que dans Postman, mais avec le client PUBLIC du front (pas de secret dans le navigateur).
// L'URL passe par le proxy Angular (dev) ou par nginx (Docker) -> Keycloak.
const TOKEN_URL = '/realms/mediconnect/protocol/openid-connect/token';
const CLIENT_ID = 'mediconnect-frontend';
const GATEWAY_CLIENT = 'mediconnect-gateway'; // client qui porte les roles (resource_access)
const STORAGE_KEY = 'mediconnect_token';

interface TokenResponse {
  access_token: string;
  expires_in: number;
}

interface JwtPayload {
  exp: number;
  preferred_username?: string;
  given_name?: string;
  resource_access?: Record<string, { roles: string[] }>;
}

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  private token = signal<string | null>(localStorage.getItem(STORAGE_KEY));
  private payload = computed(() => this.decoder(this.token()));

  username = computed(() => this.payload()?.preferred_username ?? '');
  prenom = computed(() => this.payload()?.given_name ?? this.username());
  roles = computed<string[]>(() => this.payload()?.resource_access?.[GATEWAY_CLIENT]?.roles ?? []);
  role = computed(() => this.roles()[0] ?? '');

  // Convention de demo : patient1 -> P001, medecin2 -> M002 (identifiants utilises dans les data.sql)
  patientId = computed(() => this.identifiant('patient', 'P'));
  medecinId = computed(() => this.identifiant('medecin', 'M') || 'M001');

  login(username: string, password: string): Observable<void> {
    const body = new HttpParams()
      .set('grant_type', 'password')
      .set('client_id', CLIENT_ID)
      .set('username', username)
      .set('password', password);
    const headers = new HttpHeaders({ 'Content-Type': 'application/x-www-form-urlencoded' });

    return this.http.post<TokenResponse>(TOKEN_URL, body.toString(), { headers }).pipe(
      tap((reponse) => {
        localStorage.setItem(STORAGE_KEY, reponse.access_token);
        this.token.set(reponse.access_token);
      }),
      map(() => undefined),
    );
  }

  logout(sessionExpiree = false): void {
    localStorage.removeItem(STORAGE_KEY);
    this.token.set(null);
    this.router.navigate(['/login'], { queryParams: sessionExpiree ? { expiree: 1 } : {} });
  }

  getToken(): string | null {
    return this.token();
  }

  // Methode (et non computed) : l'expiration depend de l'heure actuelle
  isLoggedIn(): boolean {
    const payload = this.payload();
    return !!payload && payload.exp * 1000 > Date.now();
  }

  hasRole(...roles: string[]): boolean {
    return roles.some((r) => this.roles().includes(r));
  }

  estAdmin(): boolean {
    return this.hasRole('ADMIN');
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

  isPatient(): boolean {
    return this.hasRole('PATIENT') && !this.hasRole('ADMIN');
  }

  private identifiant(prefixeUser: string, prefixeId: string): string {
    const match = this.username().match(new RegExp('^' + prefixeUser + '(\\d+)$'));
    return match ? prefixeId + match[1].padStart(3, '0') : '';
  }

  private decoder(token: string | null): JwtPayload | null {
    if (!token) return null;
    try {
      const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      return JSON.parse(atob(base64)) as JwtPayload;
    } catch {
      return null;
    }
  }
}
