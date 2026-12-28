import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Creneau, DemandeRendezVous, Medecin, RendezVous, StatutRendezVous } from '../models/rendez-vous';

// MS3 via la Gateway
@Injectable({
  providedIn: 'root',
})
export class RendezVousService {
  private http = inject(HttpClient);

  getMedecins(specialite?: string, ville?: string): Observable<Medecin[]> {
    let params = new HttpParams();
    if (specialite) params = params.set('specialite', specialite);
    if (ville) params = params.set('ville', ville);
    return this.http.get<Medecin[]>('/api/doctors', { params });
  }

  getCreneaux(medecinId: number): Observable<Creneau[]> {
    return this.http.get<Creneau[]>(`/api/doctors/${medecinId}/slots`);
  }

  getRendezVous(): Observable<RendezVous[]> {
    return this.http.get<RendezVous[]>('/api/appointments');
  }

  // Medecin et admin seulement
  getDemandes(): Observable<DemandeRendezVous[]> {
    return this.http.get<DemandeRendezVous[]>('/api/appointments/requests');
  }

  marquerDemandeTraitee(id: number): Observable<void> {
    return this.http.patch<void>(`/api/appointments/requests/${id}/done`, {});
  }

  reserver(patientId: string, creneauId: number, motif: string): Observable<RendezVous> {
    return this.http.post<RendezVous>('/api/appointments', { patientId, creneauId, motif });
  }

  annuler(id: number): Observable<RendezVous> {
    return this.http.patch<RendezVous>(`/api/appointments/${id}/cancel`, {});
  }

  changerStatut(id: number, statut: StatutRendezVous): Observable<RendezVous> {
    return this.http.patch<RendezVous>(`/api/appointments/${id}/status`, { statut });
  }
}
