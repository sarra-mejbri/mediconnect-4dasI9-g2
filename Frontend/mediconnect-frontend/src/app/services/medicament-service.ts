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

  // ----- Gestion (pharmacien / admin) : creation sans id, modification avec id -----
  enregistrerMedicament(m: Partial<Medicament>): Observable<Medicament> {
    return m.id
      ? this.http.put<Medicament>('/api/medications/update', m)
      : this.http.post<Medicament>('/api/medications/add', m);
  }

  supprimerMedicament(id: number): Observable<void> {
    return this.http.delete<void>(`/api/medications/delete/${id}`);
  }

  enregistrerPharmacie(p: Partial<Pharmacie>): Observable<Pharmacie> {
    return p.id
      ? this.http.put<Pharmacie>('/api/pharmacies/update', p)
      : this.http.post<Pharmacie>('/api/pharmacies/add', p);
  }

  supprimerPharmacie(id: number): Observable<void> {
    return this.http.delete<void>(`/api/pharmacies/delete/${id}`);
  }

  ajouterStock(pharmacieId: number, medicamentId: number, quantite: number, seuilAlerte: number): Observable<Stock> {
    return this.http.post<Stock>(`/api/stocks/affecter/${pharmacieId}/${medicamentId}`, { quantite, seuilAlerte });
  }

  modifierStock(stock: Stock): Observable<Stock> {
    return this.http.put<Stock>('/api/stocks/update', stock);
  }

  supprimerStock(id: number): Observable<void> {
    return this.http.delete<void>(`/api/stocks/delete/${id}`);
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
