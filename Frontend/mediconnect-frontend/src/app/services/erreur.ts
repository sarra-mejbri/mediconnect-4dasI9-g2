import { HttpErrorResponse } from '@angular/common/http';

// Message lisible a partir d'une erreur HTTP renvoyee par la Gateway ou un microservice.
// Les microservices repondent au format Problem Details (RFC 9457) :
// { title, status, detail, champs | fields, ... } ; on affiche "detail" (ou "message").
type Probleme = {
  detail?: string;
  message?: string;
  champs?: Record<string, string>;
  fields?: Record<string, string>;
};

export function messageErreur(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0 || err.status === 502 || err.status === 503) {
      return 'Le service est momentanément indisponible. Réessayez dans un instant.';
    }
    if (err.status === 401) return 'Votre session a expiré. Reconnectez-vous.';
    if (err.status === 403) return "Vous n'avez pas l'autorisation d'effectuer cette action.";

    const corps = (typeof err.error === 'object' ? err.error : null) as Probleme | null;
    // 400 de validation : on liste les champs refuses
    const champs = corps?.champs ?? corps?.fields;
    if (champs && Object.keys(champs).length) {
      return 'Données invalides : ' + Object.values(champs).join(' · ');
    }
    const texte = corps?.detail || corps?.message;
    if (texte) return texte;
    if (err.status === 404) return 'Élément introuvable.';
  }
  return 'Une erreur est survenue. Réessayez.';
}

// Date-heure locale au format attendu par Spring (LocalDateTime) : 2026-12-26T10:30:00
export function maintenantLocal(): string {
  const d = new Date();
  const p = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
}

export function aujourdhui(): string {
  return maintenantLocal().substring(0, 10);
}
