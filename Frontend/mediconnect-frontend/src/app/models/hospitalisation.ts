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

export class Sejour {
  id: number;
  dateDebut: string;
  dateFin: string | null;
  statut: StatutSejour;
  chambre: Chambre;
}

export class Sortie {
  id?: number;
  dateSortie?: string;
  observation: string;
  type: TypeSortie;
}
