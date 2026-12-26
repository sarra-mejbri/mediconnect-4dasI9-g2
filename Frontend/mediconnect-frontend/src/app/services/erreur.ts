import { HttpErrorResponse } from '@angular/common/http';

// Message lisible a partir d'une erreur HTTP renvoyee par la Gateway ou un microservice
export function messageErreur(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0 || err.status === 502 || err.status === 503) {
      return 'Le service est momentanément indisponible. Réessayez dans un instant.';
    }
    if (err.status === 403) return "Vous n'avez pas l'autorisation d'effectuer cette action.";
    if (err.status === 404) return 'Élément introuvable.';
    const corps = err.error as { message?: string; error?: string } | null;
    return corps?.message ?? 'Une erreur est survenue. Réessayez.';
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
