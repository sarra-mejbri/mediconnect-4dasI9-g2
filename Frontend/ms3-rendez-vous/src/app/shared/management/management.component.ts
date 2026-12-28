import { Component, HostListener, computed, effect, inject, input, output, signal } from '@angular/core';
import { FormControl, FormRecord, ReactiveFormsModule, Validators, FormsModule } from '@angular/forms';
import { DemoDataService, dayKey } from '../../core/data/demo-data.service';
import { EntityId } from '../../core/models/mediconnect.models';
import { Icon } from '../ui/icon';
import { PatientService } from '../../core/services/patient.service';
import { MedecinService } from '../../core/services/medecin.service';
import { SpecialiteService } from '../../core/services/specialite.service';
import { DisponibiliteService } from '../../core/services/disponibilite.service';
import { PaiementService } from '../../core/services/paiement.service';
import { RendezVousService } from '../../core/services/rendez-vous.service';
import { PaymentCheckoutComponent } from '../payments/payment-checkout.component';
import { DialogFocusDirective } from '../ui/dialog-focus.directive';
import { AgendaStore } from '../../core/state/agenda.store';
import { firstValueFrom } from 'rxjs';

export type ManagementKind = 'patients' | 'doctors' | 'specialties' | 'slots' | 'payments';
type Row = Record<string, string | number | boolean>;
type Field = { key: string; label: string; type?: 'text' | 'email' | 'number' | 'date' | 'datetime-local' | 'select';
  options?: { value: string; label: string }[]; optional?: boolean };
type Definition = { title: string; description: string; fields: Field[]; label: string };

@Component({
  selector: 'mc-management',
  imports: [ReactiveFormsModule, FormsModule, Icon, PaymentCheckoutComponent, DialogFocusDirective],
  templateUrl: './management.component.html',
})
export class ManagementComponent {
  readonly kind = input.required<ManagementKind>();
  readonly initialDoctor = input(0);
  readonly bookSlot = output<number>();
  readonly doctorSlots = output<number>();
  readonly message = output<string>();
  private readonly data = inject(DemoDataService);
  private readonly agenda = inject(AgendaStore);
  readonly liveMode = this.agenda.mode;
  readonly editable = computed(() => this.kind() === 'patients' || this.kind() === 'specialties'
    || (this.agenda.mode() === 'live' && (this.kind() === 'doctors' || (this.kind() === 'slots' && !this.absenceMode()))));
  private readonly patients = inject(PatientService);
  private readonly medecins = inject(MedecinService);
  private readonly specialites = inject(SpecialiteService);
  private readonly disponibilites = inject(DisponibiliteService);
  private readonly paiements = inject(PaiementService);
  private readonly rendezVous = inject(RendezVousService);
  readonly absenceMode = signal(false);
  readonly search = signal('');
  readonly status = signal('ALL');
  readonly date = signal('');
  readonly doctorFilter = signal(0);
  readonly specialtyFilter = signal('');
  readonly paymentPatient = signal('');
  readonly from = signal('');
  readonly to = signal('');
  readonly calendarMonth = signal(new Date(new Date().getFullYear(), new Date().getMonth(), 1));
  readonly calendarDays = computed(() => {
    const month = this.calendarMonth();
    const start = new Date(month.getFullYear(), month.getMonth(), 1, 12);
    start.setDate(start.getDate() - (start.getDay() + 6) % 7);
    return Array.from({ length: 42 }, (_, i) => {
      const d = new Date(start); d.setDate(start.getDate() + i);
      const key = dayKey(d);
      return { key, day: d.getDate(), current: d.getMonth() === month.getMonth(),
        occupied: this.disponibilites.items().some(s => s.debut.startsWith(key)) };
    });
  });
  readonly monthLabel = computed(() => this.calendarMonth().toLocaleDateString('fr-FR', { month: 'long', year: 'numeric' }));
  constructor() {
    effect(() => this.doctorFilter.set(this.initialDoctor()));
    effect(() => {
      this.kind();
      this.search.set(''); this.status.set('ALL'); this.date.set(''); this.page.set(0);
      this.specialtyFilter.set(''); this.paymentPatient.set(''); this.from.set(''); this.to.set('');
      this.absenceMode.set(false); this.modal.set(null);
    });
  }
  moveMonth(offset: number): void {
    const d = this.calendarMonth(); this.calendarMonth.set(new Date(d.getFullYear(), d.getMonth() + offset, 1));
  }
  readonly page = signal(0);
  readonly ascending = signal(true);
  readonly modal = signal<'edit' | 'detail' | 'delete' | null>(null);
  readonly selected = signal<Row | null>(null);
  readonly error = signal('');
  readonly checkout = signal(false);
  form = new FormRecord<FormControl<string>>({});
  private readonly active: Field = { key: 'actif', label: 'État', type: 'select',
    options: [{ value: 'true', label: 'Actif' }, { value: 'false', label: 'Inactif' }] };
  private doctorField(): Field {
    return { key: 'medecinId', label: 'Médecin', type: 'select',
      options: this.medecins.items().filter(d => d.actif !== false).map(d => ({ value: String(d.id), label: d.nom })) };
  }
  readonly definition = computed<Definition>(() => {
    switch (this.kind()) {
      case 'patients': return { title: 'Patients', description: 'Fiches et historique des rendez-vous.', label: 'nom',
        fields: [{ key: 'nom', label: 'Nom complet' }, { key: 'email', label: 'E-mail', type: 'email', optional: true }, this.active] };
      case 'doctors': return { title: 'Médecins', description: 'Équipe médicale et spécialités.', label: 'nom',
        fields: [
          { key: 'nom', label: 'Nom du médecin' }, { key: 'userId', label: 'Identifiant' },
          { key: 'specialite', label: 'Spécialité', type: 'select', options: this.specialites.items()
            .filter(specialite => specialite.actif !== false)
            .map(specialite => ({ value: specialite.libelle, label: specialite.libelle })) },
          { key: 'ville', label: 'Ville' },
        ] };
      case 'specialties': return { title: 'Spécialités', description: 'Catalogue des spécialités médicales.', label: 'libelle',
        fields: [{ key: 'libelle', label: 'Libellé' }, this.active] };
      case 'slots': return this.absenceMode()
        ? { title: 'Repos et congés', description: 'Périodes d’absence des médecins.', label: 'debut',
          fields: [this.doctorField(), { key: 'debut', label: 'Début', type: 'datetime-local' },
            { key: 'fin', label: 'Fin', type: 'datetime-local' }, { key: 'type', label: 'Type', type: 'select',
              options: [{ value: 'REPOS', label: 'Repos' }, { value: 'CONGE', label: 'Congé' }] }] }
        : { title: 'Disponibilités', description: 'Créneaux et calendrier des médecins.', label: 'debut',
          fields: [this.doctorField(), { key: 'debut', label: 'Début', type: 'datetime-local' },
            { key: 'fin', label: 'Fin', type: 'datetime-local' }] };
      case 'payments': return { title: 'Paiements', description: 'Historique des paiements.', label: 'reference',
        fields: [{ key: 'reference', label: 'Référence' }, { key: 'patientId', label: 'Patient' },
          { key: 'montant', label: 'Montant', type: 'number' }, { key: 'devise', label: 'Devise' },
          { key: 'statut', label: 'Statut' }, { key: 'methode', label: 'Moyen' }, { key: 'date', label: 'Date', type: 'date' }] };
    }
  });
  readonly all = computed<Row[]>(() => {
    let items: unknown[];
    switch (this.kind()) {
      case 'patients': items = this.patients.items(); break;
      case 'doctors': items = this.medecins.items(); break;
      case 'specialties': items = this.specialites.items(); break;
      case 'slots': items = this.absenceMode() ? this.data.absences.items() : this.disponibilites.items(); break;
      case 'payments': items = this.paiements.items(); break;
    }
    return items as Row[];
  });
  readonly filtered = computed(() => {
    const term = this.search().trim().toLocaleLowerCase('fr');
    const key = this.definition().label;
    const doctor = this.doctorFilter();
    return this.all().filter(r => (!term || Object.values(r).some(v => String(v).toLocaleLowerCase('fr').includes(term)))
      && (this.status() === 'ALL' || String(r['statut'] ?? r['actif']) === this.status())
      && (this.kind() !== 'doctors' || !this.specialtyFilter() || r['specialite'] === this.specialtyFilter())
      && (!this.date() || String(r['debut'] ?? r['date'] ?? '').startsWith(this.date()))
      && (this.kind() !== 'payments' || ((!this.paymentPatient() || r['patientId'] === this.paymentPatient())
        && (!this.from() || String(r['date']) >= this.from()) && (!this.to() || String(r['date']) <= this.to())))
      && (this.kind() !== 'slots' || !doctor || r['medecinId'] === doctor))
      .sort((a, b) => String(a[key] ?? '').localeCompare(String(b[key] ?? ''), 'fr') * (this.ascending() ? 1 : -1));
  });
  readonly pages = computed(() => Math.max(1, Math.ceil(this.filtered().length / 8)));
  readonly currentPage = computed(() => Math.min(this.page(), this.pages() - 1));
  readonly rows = computed(() => this.filtered().slice(this.currentPage() * 8, this.currentPage() * 8 + 8));
  readonly totalPaid = computed(() => this.paiements.items().filter(p => p.statut === 'PAYE').reduce((sum, p) => sum + p.montant, 0));
  readonly pendingPayments = computed(() => this.paiements.items().filter(p => p.statut === 'EN_ATTENTE').length);
  readonly refundedPayments = computed(() => this.paiements.items().filter(p => p.statut === 'REMBOURSE').length);
  readonly history = computed(() => this.rendezVous.items().filter(a => a.patientId === this.selected()?.['id']));
  readonly doctors = this.medecins.items;
  readonly patientsList = this.patients.items;
  value(row: Row, key: string): string {
    if (key === 'medecinId') return this.medecins.find(Number(row[key]))?.nom ?? String(row[key] ?? '');
    if (key === 'actif') return row[key] === false ? 'Inactif' : 'Actif';
    if ((key === 'debut' || key === 'fin') && row[key]) {
      const date = new Date(String(row[key]));
      if (!Number.isNaN(date.getTime())) return date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
    }
    return String(row[key] ?? '');
  }
  minDateTime(): string {
    const now = new Date(Date.now() - new Date().getTimezoneOffset() * 60_000);
    return now.toISOString().slice(0, 16);
  }
  fieldBlur(key: string): void {
    if (this.kind() !== 'slots' || key !== 'debut') return;
    const start = this.form.get('debut')?.value;
    const end = this.form.get('fin')?.value;
    if (!start || (end && end > start)) return;
    const next = new Date(start);
    if (Number.isNaN(next.getTime())) return;
    next.setMinutes(next.getMinutes() + 30);
    const local = new Date(next.getTime() - next.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
    this.form.get('fin')?.setValue(local);
  }
  title(row: Row): string { return this.value(row, this.definition().label); }
  changeTab(absence: boolean): void {
    this.absenceMode.set(absence); this.page.set(0); this.search.set(''); this.date.set(''); this.status.set('ALL');
  }
  open(mode: 'edit' | 'detail' | 'delete', row: Row | null = null): void {
    this.selected.set(row); this.error.set('');
    if (mode === 'edit') {
      const controls: Record<string, FormControl<string>> = {};
      for (const field of this.definition().fields) {
        const raw = row?.[field.key] ?? (field.key === 'actif' ? true : field.key === 'type' ? 'REPOS' : '');
        const validators = field.optional ? [] : [Validators.required];
        if (field.type === 'email') validators.push(Validators.email);
        controls[field.key] = new FormControl(String(raw), { nonNullable: true, validators });
      }
      this.form = new FormRecord(controls);
    }
    this.modal.set(mode);
  }
  close(): void { this.modal.set(null); this.error.set(''); }
  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.checkout()) this.checkout.set(false);
    else if (this.modal()) this.close();
  }
  async save(): Promise<void> {
    if (!this.editable()) { this.error.set('Connectez MS3. Cette rubrique ne dispose pas d’API d’écriture dans le backend actuel.'); return; }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set(this.form.hasError('email', ['email'])
        ? 'Saisissez une adresse e-mail valide.' : 'Complétez les champs requis.');
      return;
    }
    const v = this.form.getRawValue();
    const row = this.selected();
    const id = row?.['id'] as EntityId | undefined;
    const actif = v['actif'] === 'true';
    const medecinId = Number(v['medecinId']);
    if (this.kind() === 'slots') {
      if (!medecinId) { this.error.set('Choisissez un médecin.'); return; }
      if (!v['debut'] || !v['fin']) { this.error.set('Renseignez le début et la fin du créneau.'); return; }
      const start = new Date(v['debut']).getTime();
      const end = new Date(v['fin']).getTime();
      if (Number.isNaN(start) || Number.isNaN(end) || end <= start) {
        this.error.set('La fin du créneau doit être après son heure de début.'); return;
      }
      if (this.agenda.mode() === 'live' && start <= Date.now()) {
        this.error.set('Choisissez une date de début dans le futur.'); return;
      }
    }
    switch (this.kind()) {
      case 'patients': {
        const value = { nom: v['nom'].trim(), email: v['email'].trim(), actif };
        if (!value.nom) { this.error.set('Saisissez le nom du patient.'); return; }
        if (value.email && this.patients.items().some(p => p.email.toLowerCase() === value.email.toLowerCase() && p.id !== id)) {
          this.error.set('Cette adresse e-mail est déjà utilisée.'); return;
        }
        if (id !== undefined) this.patients.update(id, value);
        else this.patients.create(value);
        break;
      }
      case 'doctors': {
        const value = { nom: v['nom'].trim(), userId: v['userId'].trim(), specialite: v['specialite'], ville: v['ville'].trim() };
        if (this.medecins.items().some(d => d.userId === value.userId && d.id !== id)) {
          this.error.set('Cet identifiant est déjà utilisé.'); return;
        }
        try {
          if (this.agenda.mode() === 'live') {
            const saved = id !== undefined
              ? await firstValueFrom(this.medecins.updateApi(Number(id), value))
              : await firstValueFrom(this.medecins.createApi(value));
            if (id !== undefined) this.medecins.update(id, saved);
            else this.data.medecins.replace([...this.data.medecins.items(), saved]);
          }
        } catch (error) {
          this.error.set(error instanceof Error ? error.message : 'Enregistrement du médecin impossible.');
          return;
        }
        break;
      }
      case 'specialties': {
        const value = { libelle: v['libelle'].trim(), actif };
        if (!value.libelle) { this.error.set('Saisissez le nom de la spécialité.'); return; }
        if (this.specialites.items().some(s => s.libelle.toLocaleLowerCase('fr') === value.libelle.toLocaleLowerCase('fr') && s.id !== id)) {
          this.error.set('Cette spécialité existe déjà.'); return;
        }
        if (id !== undefined) this.specialites.update(id, value);
        else this.specialites.create(value);
        break;
      }
      case 'slots': {
        const interval = { medecinId, debut: v['debut'], fin: v['fin'] };
        if (this.absenceMode()) {
          return;
        } else {
          const current = id === undefined ? undefined : this.disponibilites.find(id);
          if (current && !current.disponible) { this.error.set('Un créneau réservé ne peut pas être modifié.'); return; }
          if (this.disponibilites.items().some(s => s.id !== id && s.medecinId === medecinId && s.debut < interval.fin && s.fin > interval.debut)) {
            this.error.set('Ce créneau chevauche un créneau existant.'); return;
          }
          try {
            if (this.agenda.mode() === 'live') {
              const saved = id !== undefined
                ? await firstValueFrom(this.disponibilites.updateApi(Number(id), interval))
                : await firstValueFrom(this.medecins.createSlotApi(medecinId, { debut: interval.debut, fin: interval.fin }));
              if (id !== undefined) this.disponibilites.update(id, saved);
              else this.data.disponibilites.replace([...this.disponibilites.items(), saved]);
            }
          } catch (error) {
            this.error.set(error instanceof Error ? error.message : 'Enregistrement du créneau impossible.');
            return;
          }
        }
        break;
      }
      case 'payments': return;
    }
    this.close();
    this.message.emit(this.kind() === 'patients'
      ? 'Fiche patient enregistrée dans ce navigateur.'
      : this.kind() === 'specialties'
        ? 'Spécialité enregistrée dans ce navigateur.'
        : 'Modification enregistrée dans MS3.');
  }
  async remove(): Promise<void> {
    if (!this.editable()) { this.error.set('Connectez MS3. Cette rubrique ne dispose pas d’API d’écriture dans le backend actuel.'); return; }
    const row = this.selected(); if (!row) return;
    const id = row['id'] as EntityId;
    try {
      if (this.kind() === 'doctors') {
        await firstValueFrom(this.medecins.deleteApi(Number(id)));
        this.medecins.remove(id);
      } else if (this.kind() === 'patients') {
        this.patients.remove(id);
      } else if (this.kind() === 'specialties') {
        this.specialites.remove(id);
      } else if (this.kind() === 'slots' && !this.absenceMode()) {
        if (!row['disponible']) { this.error.set('Ce créneau est réservé.'); return; }
        await firstValueFrom(this.disponibilites.deleteApi(Number(id)));
        this.disponibilites.remove(id);
      } else {
        return;
      }
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Suppression dans MS3 impossible.');
      return;
    }
    this.close(); this.message.emit(this.kind() === 'patients' || this.kind() === 'specialties'
      ? 'Élément supprimé de ce navigateur.' : 'Action enregistrée dans MS3.');
  }
}
