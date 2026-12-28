export type EntityId = number | string;
export interface Entity { id: EntityId }
export type Status = 'RESERVE' | 'CONFIRME' | 'ANNULE' | 'HONORE';
export type ConsultationMode = 'EN_LIGNE' | 'PRESENTIEL';
export interface Doctor {
  id: number; userId: string; nom: string; specialite: string; ville: string; email?: string; actif?: boolean;
}
export interface Patient { id: string; nom: string; email: string; actif: boolean }
export interface Specialty { id: number; libelle: string; actif: boolean }
export interface Slot { id: number; medecinId: number; debut: string; fin: string; disponible: boolean }
export interface Absence { id: number; medecinId: number; debut: string; fin: string; type: 'REPOS' | 'CONGE' }
export interface Appointment {
  id: number; patientId: string; motif: string; statut: Status; creeLe: string;
  creneauId: number; debut: string; fin: string; medecinId: number; nomMedecin: string;
  modeConsultation?: ConsultationMode;
}
export type PaymentStatus = 'EN_ATTENTE' | 'PAYE' | 'ECHOUE' | 'REMBOURSE';
export type PaymentMethod = 'STRIPE' | 'ESPECES' | 'CARTE_CABINET';
export interface Payment {
  id: number; appointmentId: number; patientId: string; montant: number; devise: string;
  statut: PaymentStatus; methode: PaymentMethod; date: string; reference: string;
}
export interface LocalNotification {
  id: number; appointmentId: number; type: string; visibleAt: string; read: boolean;
}
export interface Teleconsultation {
  id: number; appointmentId: number; patientId: string; medecinId: number;
  statut: 'EN_ATTENTE' | 'TERMINEE';
}
export interface Page<T> { content: T[]; totalElements: number; totalPages: number; number: number; size: number }
export interface Query { search?: string; page?: number; size?: number; sort?: string; [key: string]: string | number | undefined }
