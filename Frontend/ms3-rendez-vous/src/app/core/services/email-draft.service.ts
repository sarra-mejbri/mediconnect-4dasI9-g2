import { Injectable, signal } from '@angular/core';

export interface ReminderDraft { patientId: string; message: string }

@Injectable({ providedIn: 'root' })
export class EmailDraftService {
  readonly reminder = signal<ReminderDraft | null>(null);
  take(): ReminderDraft | null {
    const draft = this.reminder();
    this.reminder.set(null);
    return draft;
  }
}
