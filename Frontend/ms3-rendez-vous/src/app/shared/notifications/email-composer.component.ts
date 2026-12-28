import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { DemoDataService } from '../../core/data/demo-data.service';
import { supportedEmailValidator } from '../utils/email-address';
import { EmailDraftService } from '../../core/services/email-draft.service';

type RecipientKind = 'free' | 'patient' | 'doctor';

@Component({
  selector: 'mc-email-composer',
  imports: [ReactiveFormsModule],
  templateUrl: './email-composer.component.html',
})
export class EmailComposerComponent {
  private readonly http = inject(HttpClient);
  readonly data = inject(DemoDataService);
  readonly role = signal<RecipientKind>('free');
  readonly person = signal('');
  readonly service = signal<'loading' | 'ready' | 'unconfigured' | 'offline'>('loading');
  readonly testSender = signal(false);
  readonly busy = signal(false);
  readonly feedback = signal('');
  readonly failed = signal(false);
  readonly form = new FormGroup({
    to: new FormControl('rawenaaouina@gmail.com', {
      nonNullable: true, validators: [Validators.required, Validators.email, supportedEmailValidator],
    }),
    subject: new FormControl('Notification MediConnect', { nonNullable: true, validators: [Validators.required, Validators.maxLength(160)] }),
    text: new FormControl('Bonjour, vous avez une notification dans votre espace MediConnect. Merci.', {
      nonNullable: true, validators: [Validators.required, Validators.maxLength(5000)],
    }),
  });
  constructor() {
    const draft = inject(EmailDraftService).take();
    if (draft) {
      const patient = this.data.patients.find(draft.patientId);
      if (patient) {
        this.role.set('patient'); this.person.set(patient.id);
        this.form.controls.to.setValue(patient.email);
      }
      this.form.patchValue({ subject: 'Rappel de rendez-vous MediConnect', text: draft.message });
    }
    void this.checkService();
  }
  async checkService(): Promise<void> {
    this.service.set('loading');
    try {
      const result = await firstValueFrom(this.http.get<{ configured: boolean; testSender?: boolean }>('/mail-api/status'));
      this.testSender.set(!!result.testSender);
      this.service.set(result.configured ? 'ready' : 'unconfigured');
    } catch { this.service.set('offline'); }
  }
  changeRole(event: Event): void {
    this.role.set((event.target as HTMLSelectElement).value as RecipientKind);
    this.person.set(''); this.form.controls.to.reset(); this.feedback.set('');
  }
  selectPerson(event: Event): void {
    const id = (event.target as HTMLSelectElement).value;
    this.person.set(id); this.feedback.set('');
    const email = this.role() === 'patient' ? this.data.patients.find(id)?.email
      : this.data.medecins.find(Number(id))?.email;
    this.form.controls.to.setValue(email ?? '');
  }
  saveAddress(): void {
    this.form.controls.to.markAsTouched();
    if (!this.person() || this.form.controls.to.invalid) return;
    const email = this.form.controls.to.value.trim();
    if (this.role() === 'patient') this.data.patients.update(this.person(), { email });
    if (this.role() === 'doctor') this.data.medecins.update(Number(this.person()), { email });
    this.failed.set(false); this.feedback.set('Adresse enregistrée sur cet appareil.');
  }
  async send(): Promise<void> {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.busy()) return;
    if (this.service() !== 'ready') {
      this.failed.set(true);
      this.feedback.set(this.service() === 'unconfigured'
        ? 'Envoi non activé : ajoutez RESEND_API_KEY dans .env.mail.local, puis redémarrez npm start.'
        : this.service() === 'offline'
          ? 'Service e-mail local indisponible : redémarrez npm start.'
          : 'Vérification du service e-mail en cours. Réessayez dans un instant.');
      return;
    }
    const value = this.form.getRawValue();
    this.busy.set(true); this.feedback.set('');
    try {
      await firstValueFrom(this.http.post('/mail-api/send', {
        to: value.to.trim(), subject: value.subject.trim(), text: value.text.trim(),
      }));
      this.failed.set(false);
      this.feedback.set('Envoi accepté par le prestataire. Vérifiez la boîte de réception et les courriers indésirables.');
    } catch (error: unknown) {
      const response = error as { error?: { error?: string } };
      this.failed.set(true);
      this.feedback.set(response.error?.error ?? 'Envoi impossible. Vérifiez le service e-mail avant de réessayer.');
    } finally { this.busy.set(false); }
  }
}
