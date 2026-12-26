// MS7 - Prediction et recommandation (service Python)
export type NiveauRisque = 'FAIBLE' | 'MOYEN' | 'ELEVE' | 'INCONNU';

export class PrevisionMedicament {
  pharmacieId: number;
  medicamentId: number;
  demandePrevue: number;
  horizonJours: number;
  intervalle90: number[];
  demandeParJour: number[];
  stockConnu: number | null;
  probabiliteRupture: number | null;
  risqueRupture: NiveauRisque;
  modele: string;
}

export class Reapprovisionnement {
  medicamentId: number;
  stockActuel: number;
  demandePrevue: number;
  besoinNiveauService95: number;
  quantiteACommander: number;
  probabiliteRupture: number;
}

export class JourChambres {
  date: string;
  admissionsPrevues: number;
  sortiesPrevues: number;
  occupationPrevue: number;
  tauxOccupation: number;
}

export class PrevisionChambres {
  occupationActuelle: number;
  capacite: number;
  modeles?: { admissions: string; sorties: string };
  jours: JourChambres[];
}

export class Observance {
  patientId: string;
  prisesConfirmees: number;
  prisesOubliees: number;
  tauxObservance: number | null;
  risqueOubliDemainParHeure: Record<string, number>;
  recommandation: string;
  modele: string;
}
