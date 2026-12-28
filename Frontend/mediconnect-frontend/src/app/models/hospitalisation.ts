// MS6 - Hospitalisation et gestion des sejours
export type StatutSejour = 'EN_COURS' | 'TERMINE';
export type TypeAdmission = 'URGENCE' | 'PROGRAMMEE';
export type TypeSortie = 'DOMICILE' | 'TRANSFERT';

export class Admission {
  id?: number;
  patientId: string;
  medecinId: string;
  dateAdmission?: string;
  motif: string;
  type: TypeAdmission;
  statut?: StatutSejour;
}

export class Chambre {
  id: number;
  numero: string;
  service: string;
  type: 'SIMPLE' | 'SOINS_INTENSIFS';
}

// Champs saisis par l'admin (l'id est donne par MS6)
export type ChambreSaisie = Omit<Chambre, 'id'>;

export class Sejour {
  id: number;
  dateDebut: string;
  dateFin: string | null;
  statut: StatutSejour;
  chambre: Chambre;
}

// Resultat d'analyse critique recu de MS2 : hospitalisation possible, a decider par le medecin
export class AlerteHospitalisation {
  id: number;
  patientId: string;
  demandeId: number | null;
  date: string;
}

export class Sortie {
  id?: number;
  dateSortie?: string;
  observation: string;
  type: TypeSortie;
  creneauId?: number | null; // envoye : creneau MS3 a reserver pour le suivi
  rendezVousId?: number | null; // recu : rendez-vous cree par MS3
  statutRendezVous?: 'PLANIFIE' | 'A_PLANIFIER';
}
