import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Observance,
  PrevisionChambres,
  PrevisionMedicament,
  Reapprovisionnement,
} from '../models/prediction';

// MS7 (Python / FastAPI) via la Gateway
@Injectable({
  providedIn: 'root',
})
export class PredictionService {
  private http = inject(HttpClient);

  getPrevisionsMedicaments(pharmacieId?: number): Observable<PrevisionMedicament[]> {
    const params = pharmacieId ? new HttpParams().set('pharmacieId', pharmacieId) : new HttpParams();
    return this.http.get<PrevisionMedicament[]>('/api/forecast/medications', { params });
  }

  getPharmaciesRecommandees(medicamentId: number): Observable<PrevisionMedicament[]> {
    const params = new HttpParams().set('medicamentId', medicamentId);
    return this.http.get<PrevisionMedicament[]>('/api/recommendations/pharmacies', { params });
  }

  getReapprovisionnement(pharmacieId: number): Observable<Reapprovisionnement[]> {
    const params = new HttpParams().set('pharmacieId', pharmacieId);
    return this.http.get<Reapprovisionnement[]>('/api/recommendations/restock', { params });
  }

  getPrevisionChambres(jours = 7): Observable<PrevisionChambres> {
    const params = new HttpParams().set('jours', jours);
    return this.http.get<PrevisionChambres>('/api/forecast/rooms', { params });
  }

  getObservance(patientId: string): Observable<Observance> {
    const params = new HttpParams().set('patientId', patientId);
    return this.http.get<Observance>('/api/forecast/adherence', { params });
  }

  // Genere 90 jours d'historique de demonstration puis reentraine les modeles
  genererDemo(jours = 90): Observable<unknown> {
    const params = new HttpParams().set('jours', jours);
    return this.http.post('/api/demo/seed', {}, { params });
  }
}
