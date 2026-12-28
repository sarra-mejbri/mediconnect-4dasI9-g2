import { AbstractControl, ValidationErrors } from '@angular/forms';

export function isSupportedEmail(value: string): boolean {
  const email = value.trim();
  return email.length <= 254 && /^[^\s@]+@(gmail\.com|esprit\.tn)$/i.test(email);
}

export function supportedEmailValidator(control: AbstractControl): ValidationErrors | null {
  const value = String(control.value ?? '').trim();
  return !value || isSupportedEmail(value) ? null : { unsupportedEmail: true };
}
