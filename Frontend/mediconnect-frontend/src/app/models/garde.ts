// MS5 - Gardes et urgences
export class Zone {
  id: number;
  nom: string;
  ville: string;
  latitude: number;
  longitude: number;
}

export class Garde {
  id: number;
  pharmacieId: number;
  nomPharmacie: string;
  adressePharmacie: string | null;
  telephonePharmacie: string | null;
  stockFaible: boolean;
  date: string;
  heureDebut: string;
  heureFin: string;
  zoneId: number;
  zone: string;
  ville: string;
}

export class ServiceUrgence {
  id: number;
  nom: string;
  type: 'HOPITAL' | 'CLINIQUE' | 'SAMU' | 'PROTECTION_CIVILE';
  adresse: string;
  latitude: number;
  longitude: number;
  telephone: string;
  ouvert24h: boolean;
  zoneId: number;
  zone: string;
  ville: string;
  distanceKm: number | null;
  chambresDisponibles: number | null;
}
