import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Analyse, DemandeAnalyse, Laboratoire, Resultat } from '../models/analyse';

// MS2 via la Gateway
@Injectable({
  providedIn: 'root',
})
export class AnalyseService {
  private http = inject(HttpClient);

  getLaboratoires(): Observable<Laboratoire[]> {
    return this.http.get<Laboratoire[]>('/api/labs');
  }

  getDemandes(patientId?: string, statut?: string): Observable<DemandeAnalyse[]> {
    let params = new HttpParams();
    if (patientId) params = params.set('patientId', patientId);
    if (statut) params = params.set('statut', statut);
    return this.http.get<DemandeAnalyse[]>('/api/lab-requests', { params });
  }

  getAnalyses(demandeId: number): Observable<Analyse[]> {
    return this.http.get<Analyse[]>(`/api/lab-requests/${demandeId}/analyses`);
  }

  getResultat(analyseId: number): Observable<Resultat> {
    return this.http.get<Resultat>(`/api/analyses/${analyseId}/result`);
  }

  ajouterResultat(analyseId: number, resultat: Resultat): Observable<Resultat> {
    return this.http.post<Resultat>(`/api/analyses/${analyseId}/result`, resultat);
  }
}
