// MS3 - Rendez-vous medicaux
export class Medecin {
  id: number;
  userId: string;
  nom: string;
  specialite: string;
  ville: string;
}

export class Creneau {
  id: number;
  medecinId: number;
  debut: string;
  fin: string;
  disponible: boolean;
}

export type StatutRendezVous = 'RESERVE' | 'CONFIRME' | 'ANNULE' | 'HONORE';

// Creee par MS3 quand un resultat d'analyse est critique
export class DemandeRendezVous {
  id: number;
  patientId: string;
  demandeAnalyseId: number | null;
  motif: string;
  prioritaire: boolean;
  date: string;
}

export class RendezVous {
  id: number;
  patientId: string;
  motif: string;
  statut: StatutRendezVous;
  creeLe: string;
  creneauId: number;
  debut: string;
  fin: string;
  medecinId: number;
  nomMedecin: string;
}
