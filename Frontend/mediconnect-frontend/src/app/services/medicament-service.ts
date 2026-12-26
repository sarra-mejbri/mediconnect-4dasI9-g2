import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Medicament, Pharmacie, Reservation, StatutReservation, Stock } from '../models/medicament';

// MS1 via la Gateway
@Injectable({
  providedIn: 'root',
})
export class MedicamentService {
  private http = inject(HttpClient);

  getMedicaments(): Observable<Medicament[]> {
    return this.http.get<Medicament[]>('/api/medications/all');
  }

  getPharmacies(): Observable<Pharmacie[]> {
    return this.http.get<Pharmacie[]>('/api/pharmacies/all');
  }

  getStocksPharmacie(pharmacieId: number): Observable<Stock[]> {
    return this.http.get<Stock[]>(`/api/stocks/pharmacie/${pharmacieId}`);
  }

  getReservations(): Observable<Reservation[]> {
    return this.http.get<Reservation[]>('/api/reservations/all');
  }

  getReservationsPatient(patientId: string): Observable<Reservation[]> {
    return this.http.get<Reservation[]>(`/api/reservations/patient/${patientId}`);
  }

  reserver(stockId: number, patientId: string, quantite: number): Observable<Reservation> {
    return this.http.post<Reservation>(`/api/reservations/add/${stockId}`, { patientId, quantite });
  }

  changerStatut(id: number, statut: StatutReservation): Observable<Reservation> {
    return this.http.put<Reservation>(`/api/reservations/changer-statut/${id}/${statut}`, {});
  }
}
