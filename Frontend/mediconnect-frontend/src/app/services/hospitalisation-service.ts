import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Admission, AlerteHospitalisation, Chambre, ChambreSaisie, Sejour, Sortie } from '../models/hospitalisation';

// MS6 via la Gateway
@Injectable({
  providedIn: 'root',
})
export class HospitalisationService {
  private http = inject(HttpClient);

  getAdmissions(patientId?: string, statut?: string): Observable<Admission[]> {
    let params = new HttpParams();
    if (patientId) params = params.set('patientId', patientId);
    if (statut) params = params.set('statut', statut);
    return this.http.get<Admission[]>('/api/admissions', { params });
  }

  creerAdmission(admission: Admission): Observable<Admission> {
    return this.http.post<Admission>('/api/admissions', admission);
  }

  getAlertes(): Observable<AlerteHospitalisation[]> {
    return this.http.get<AlerteHospitalisation[]>('/api/admissions/alerts');
  }

  ignorerAlerte(id: number): Observable<AlerteHospitalisation> {
    return this.http.put<AlerteHospitalisation>(`/api/admissions/alerts/${id}/ignore`, {});
  }

  getChambres(): Observable<Chambre[]> {
    return this.http.get<Chambre[]>('/api/rooms');
  }

  getChambresDisponibles(): Observable<Chambre[]> {
    return this.http.get<Chambre[]>('/api/rooms/available');
  }

  // Admin seulement
  creerChambre(chambre: ChambreSaisie): Observable<Chambre> {
    return this.http.post<Chambre>('/api/rooms', chambre);
  }

  modifierChambre(id: number, chambre: ChambreSaisie): Observable<Chambre> {
    return this.http.put<Chambre>(`/api/rooms/${id}`, chambre);
  }

  supprimerChambre(id: number): Observable<void> {
    return this.http.delete<void>(`/api/rooms/${id}`);
  }

  getSejours(admissionId: number): Observable<Sejour[]> {
    return this.http.get<Sejour[]>(`/api/admissions/${admissionId}/stays`);
  }

  affecterChambre(admissionId: number, chambreId: number): Observable<Sejour> {
    return this.http.post<Sejour>(`/api/admissions/${admissionId}/stays`, { chambreId });
  }

  getSortie(admissionId: number): Observable<Sortie> {
    return this.http.get<Sortie>(`/api/admissions/${admissionId}/discharge`);
  }

  enregistrerSortie(admissionId: number, sortie: Sortie): Observable<Sortie> {
    return this.http.post<Sortie>(`/api/admissions/${admissionId}/discharge`, sortie);
  }

  modifierSortie(admissionId: number, sortie: Sortie): Observable<Sortie> {
    return this.http.put<Sortie>(`/api/admissions/${admissionId}/discharge`, sortie);
  }
}
