// MS4 - Traitements, prescriptions, prises et rappels
export type StatutTraitement = 'EN_COURS' | 'TERMINE' | 'ANNULE';
export type StatutPrise = 'PREVUE' | 'CONFIRMEE' | 'OUBLIEE';

export class Traitement {
  id?: number;
  patientId: string;
  medecinId: string;
  dateDebut: string;
  dateFin: string | null;
  statut?: StatutTraitement;
}

// Medicament recupere par MS4 aupres de MS1 (OpenFeign)
export class MedicamentResume {
  id: number;
  nom: string;
  dosage: string;
  forme: string;
}

export class Prescription {
  id?: number;
  medicamentId: number;
  posologie: string;
  frequenceParJour: number;
  heuresPrise: string;
  medicament?: MedicamentResume | null;
}

export class Prise {
  id?: number;
  datePrevue: string;
  datePrise: string | null;
  statut: StatutPrise;
}

export class Rappel {
  id: number;
  patientId: string;
  type: 'PRISE' | 'RENDEZ_VOUS' | 'RESULTAT';
  dateEnvoi: string;
  message: string;
  envoye: boolean;
}
