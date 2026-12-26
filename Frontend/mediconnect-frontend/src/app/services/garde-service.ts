import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Garde, ServiceUrgence, Zone } from '../models/garde';

// MS5 via la Gateway
@Injectable({
  providedIn: 'root',
})
export class GardeService {
  private http = inject(HttpClient);

  getZones(): Observable<Zone[]> {
    return this.http.get<Zone[]>('/api/zones');
  }

  getGardes(): Observable<Garde[]> {
    return this.http.get<Garde[]>('/api/on-call/shifts');
  }

  getPharmaciesDeGarde(zone: string, date: string): Observable<Garde[]> {
    const params = new HttpParams().set('zone', zone).set('date', date);
    return this.http.get<Garde[]>('/api/on-call/pharmacies', { params });
  }

  getUrgencesProches(lat: number, lng: number, rayonKm: number): Observable<ServiceUrgence[]> {
    const params = new HttpParams().set('lat', lat).set('lng', lng).set('rayonKm', rayonKm);
    return this.http.get<ServiceUrgence[]>('/api/on-call/emergency-services', { params });
  }
}
