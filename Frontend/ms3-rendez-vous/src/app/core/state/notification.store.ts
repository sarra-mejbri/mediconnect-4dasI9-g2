import { Injectable, computed, inject, signal } from '@angular/core';
import { DemoDataService } from '../data/demo-data.service';

export function validEmail(value: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim()) && value.trim().length <= 254;
}
export function notificationTitle(type: string): string {
  return ({ CREATION: 'Rendez-vous réservé', CONFIRMATION: 'Rendez-vous confirmé',
    ANNULATION: 'Rendez-vous annulé', MODIFICATION: 'Rendez-vous modifié', TERMINER: 'Consultation terminée',
    RAPPEL: 'Rappel de rendez-vous' } as Record<string, string>)[type] ?? 'Mise à jour du rendez-vous';
}
@Injectable({ providedIn: 'root' })
export class NotificationStore {
  private readonly data = inject(DemoDataService);
  readonly email = signal('');
  readonly error = signal('');
  readonly feed = computed(() => this.data.notifications.items().flatMap(n => {
    const a = this.data.rendezVous.find(n.appointmentId);
    return a ? [{ ...n, key: String(n.id), doctor: a.nomMedecin, appointmentTime: a.debut }] : [];
  }).sort((a, b) => b.visibleAt.localeCompare(a.visibleAt)));
  readonly unread = computed(() => this.feed().filter(n => !n.read).length);
  constructor() {
    try {
      const saved = localStorage.getItem('mediconnect.notification.email') ?? '';
      if (validEmail(saved)) this.email.set(saved);
    } catch { /* stockage indisponible */ }
  }
  save(email: string): boolean {
    if (!validEmail(email)) return false;
    this.email.set(email.trim());
    try { localStorage.setItem('mediconnect.notification.email', email.trim()); } catch { /* stockage indisponible */ }
    return true;
  }
  markRead(): void { this.markKeys(this.feed().map(n => n.key)); }
  markKeys(keys: string[]): void {
    for (const n of this.data.notifications.items()) if (keys.includes(String(n.id))) this.data.notifications.update(n.id, { read: true });
  }
}
