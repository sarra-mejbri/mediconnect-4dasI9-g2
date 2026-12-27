import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Prescription, Prise, Rappel, Traitement } from '../models/traitement';

// MS4 via la Gateway (endpoints securises par roles : @PreAuthorize)
@Injectable({
  providedIn: 'root',
})
export class TraitementService {
  private http = inject(HttpClient);

  getTraitements(patientId?: string): Observable<Traitement[]> {
    const params = patientId ? new HttpParams().set('patientId', patientId) : new HttpParams();
    return this.http.get<Traitement[]>('/api/treatments', { params });
  }

  getTraitement(id: number): Observable<Traitement> {
    return this.http.get<Traitement>(`/api/treatments/${id}`);
  }

  creerTraitement(traitement: Traitement): Observable<Traitement> {
    return this.http.post<Traitement>('/api/treatments', traitement);
  }

  modifierTraitement(id: number, traitement: Traitement): Observable<Traitement> {
    return this.http.put<Traitement>(`/api/treatments/${id}`, traitement);
  }

  // Chaque prescription contient le medicament recupere aupres de MS1 (OpenFeign)
  getPrescriptions(traitementId: number): Observable<Prescription[]> {
    return this.http.get<Prescription[]>(`/api/treatments/${traitementId}/prescriptions`);
  }

  ajouterPrescription(traitementId: number, prescription: Prescription): Observable<Prescription> {
    return this.http.post<Prescription>(`/api/treatments/${traitementId}/prescriptions`, prescription);
  }

  getPrises(prescriptionId: number): Observable<Prise[]> {
    return this.http.get<Prise[]>(`/api/prescriptions/${prescriptionId}/intakes`);
  }

  planifierPrise(prescriptionId: number, prise: Prise): Observable<Prise> {
    return this.http.post<Prise>(`/api/prescriptions/${prescriptionId}/intakes`, prise);
  }

  // CONFIRMEE / OUBLIEE -> MS4 publie l'evenement dans RabbitMQ vers MS7
  modifierPrise(prise: Prise): Observable<Prise> {
    return this.http.put<Prise>(`/api/intakes/${prise.id}`, prise);
  }

  getRappels(patientId?: string): Observable<Rappel[]> {
    const params = patientId ? new HttpParams().set('patientId', patientId) : new HttpParams();
    return this.http.get<Rappel[]>('/api/reminders', { params });
  }
}
