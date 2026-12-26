// MS2 - Analyses medicales et laboratoires
export class Laboratoire {
  id: number;
  nom: string;
  adresse: string;
  ville: string;
  telephone: string;
}

export type StatutDemande = 'EN_ATTENTE' | 'PRELEVEE' | 'EN_COURS' | 'TERMINEE' | 'ANNULEE';
export type Interpretation = 'NORMAL' | 'ANORMAL' | 'CRITIQUE';

export class DemandeAnalyse {
  id: number;
  patientId: string;
  medecinId: string;
  datePrelevement: string;
  priorite: 'NORMALE' | 'URGENTE';
  statut: StatutDemande;
}

export class Analyse {
  id: number;
  type: string;
  description: string;
}

export class Resultat {
  id?: number;
  valeurs: Record<string, unknown>;
  unite: string;
  interpretation: Interpretation;
  dateResultat?: string;
}
