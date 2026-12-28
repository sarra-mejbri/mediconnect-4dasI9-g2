import { Injectable, signal } from '@angular/core';
import { Absence, Appointment, Doctor, Entity, EntityId, LocalNotification, Patient, Payment, Slot, Specialty } from '../models/mediconnect.models';

export function dayKey(date: Date): string {
  return date.getFullYear() + '-' + String(date.getMonth() + 1).padStart(2, '0') + '-' + String(date.getDate()).padStart(2, '0');
}

export class LocalCollection<T extends Entity> {
  readonly items = signal<T[]>([]);
  private sequence = 0;
  constructor(private readonly stringIds = false) {}
  replace(items: T[]): void {
    this.items.set(items);
    this.sequence = Math.max(0, ...items.map(x => Number(String(x.id).replace(/^patient-/, '')) || 0));
  }
  add(value: Omit<T, 'id'>): T {
    const id = this.stringIds ? 'patient-' + ++this.sequence : ++this.sequence;
    const item = { ...value, id } as T;
    this.items.update(items => [...items, item]); return item;
  }
  update(id: EntityId, value: Partial<Omit<T, 'id'>>): void {
    this.items.update(items => items.map(item => item.id === id ? { ...item, ...value } : item));
  }
  remove(id: EntityId): void { this.items.update(items => items.filter(item => item.id !== id)); }
  find(id: EntityId): T | undefined { return this.items().find(item => item.id === id); }
}

/** In-memory cache for data returned by APIs. It starts empty and never fabricates records. */
@Injectable({ providedIn: 'root' })
export class DemoDataService {
  readonly rendezVous = new LocalCollection<Appointment>();
  readonly patients = new LocalCollection<Patient>(true);
  readonly medecins = new LocalCollection<Doctor>();
  readonly specialites = new LocalCollection<Specialty>();
  readonly disponibilites = new LocalCollection<Slot>();
  readonly absences = new LocalCollection<Absence>();
  readonly paiements = new LocalCollection<Payment>();
  readonly notifications = new LocalCollection<LocalNotification>();

  clear(): void {
    // Patient records are managed in the browser because MS3 has no patient endpoint.
    this.rendezVous.replace([]); this.medecins.replace([]);
    // Specialty catalogue is also browser-managed; connecting or disconnecting
    // MS3 must not erase it.
    this.disponibilites.replace([]); this.absences.replace([]);
    this.paiements.replace([]); this.notifications.replace([]);
  }
  notify(appointmentId: number, type: string): void {
    this.notifications.add({ appointmentId, type, visibleAt: new Date().toISOString(), read: false });
  }
}
