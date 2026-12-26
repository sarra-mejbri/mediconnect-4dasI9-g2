// MS1 - Medicaments, pharmacies, stocks et reservations
export class Medicament {
  id: number;
  nom: string;
  dosage: string;
  forme: string;
  surOrdonnance: boolean;
}

export class Pharmacie {
  id: number;
  nom: string;
  adresse: string;
  ville: string;
  telephone: string;
}

export class Stock {
  id: number;
  quantite: number;
  seuilAlerte: number;
  majLe: string;
  pharmacie: Pharmacie;
  medicament: Medicament;
}

export type StatutReservation = 'EN_ATTENTE' | 'CONFIRMEE' | 'RETIREE' | 'ANNULEE';

export class Reservation {
  id: number;
  patientId: string;
  quantite: number;
  creeLe: string;
  statut: StatutReservation;
  stock: Stock;
}
