import { Injectable, computed, inject, signal } from '@angular/core';
import { forkJoin, firstValueFrom, map, of } from 'rxjs';
import { DemoDataService } from '../data/demo-data.service';
import { Appointment, Doctor, Slot } from '../models/mediconnect.models';
import { MedecinService } from '../services/medecin.service';
import { DisponibiliteService } from '../services/disponibilite.service';
import { RendezVousService } from '../services/rendez-vous.service';
export { dayKey } from '../data/demo-data.service';
export type { Appointment, Doctor, Slot, Status } from '../models/mediconnect.models';

@Injectable({ providedIn: 'root' })
export class AgendaStore {
  private readonly data = inject(DemoDataService);
  private readonly medecinsApi = inject(MedecinService);
  private readonly creneauxApi = inject(DisponibiliteService);
  private readonly rendezVousApi = inject(RendezVousService);
  readonly doctors = this.data.medecins.items;
  readonly slots = this.data.disponibilites.items;
  readonly appointments = this.data.rendezVous.items;
  readonly mode = signal<'offline' | 'live'>('offline');
  readonly busy = signal(false);
  readonly error = signal('');
  readonly connecting = signal(false);
  readonly available = computed(() => this.slots().filter(s => s.disponible && new Date(s.debut).getTime() > Date.now()
    && this.doctors().some(d => d.id === s.medecinId && d.actif !== false)
    && !this.data.absences.items().some(a => a.medecinId === s.medecinId && a.debut < s.fin && a.fin > s.debut)));
  async connect(): Promise<void> {
    this.connecting.set(true);
    this.error.set('');
    this.data.clear();
    try {
      const core = await firstValueFrom(forkJoin({
        doctors: this.medecinsApi.api.list().pipe(map(page => page.content)),
        appointments: this.rendezVousApi.api.list().pipe(map(page => page.content)),
      }));
      const groupedSlots = core.doctors.length
        ? await firstValueFrom(forkJoin(core.doctors.map(doctor => this.medecinsApi.slotsApi(doctor.id))))
        : [];
      this.data.medecins.replace(core.doctors);
      this.data.disponibilites.replace(groupedSlots.flat());
      this.data.rendezVous.replace(core.appointments);
      this.data.notifications.replace([]);
      this.mode.set('live');
    } catch (error) {
      this.data.clear();
      this.mode.set('offline');
      this.error.set(error instanceof Error ? error.message : 'Connexion au backend MS3 impossible.');
      throw error;
    } finally {
      this.connecting.set(false);
    }
  }
  disconnect(): void {
    this.data.clear();
    this.mode.set('offline');
    this.error.set('');
  }
  async reserve(slotId: number, patientId: string, motif: string, tele = false): Promise<boolean> {
    this.error.set('');
    if (this.mode() !== 'live') { this.error.set('Connectez-vous au backend MS3 avant de réserver.'); return false; }
    const slot = this.available().find(s => s.id === slotId);
    const doctor = this.doctors().find(d => d.id === slot?.medecinId);
    if (!slot || !doctor || !patientId.trim() || !motif.trim()) {
      this.error.set('Choisissez un créneau disponible, un patient et un motif.'); return false;
    }
    this.busy.set(true);
    try {
      const appointment = await firstValueFrom(this.rendezVousApi.reserveApi(slot.id, patientId, motif));
      this.data.rendezVous.replace([...this.data.rendezVous.items(), appointment]);
      this.data.disponibilites.update(slot.id, { disponible: false });
      this.data.notify(appointment.id, 'CREATION'); return true;
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Réservation MS3 impossible.');
      return false;
    } finally { this.busy.set(false); }
  }
  async updateAppointment(id: number, motif: string, slotId?: number): Promise<boolean> {
    this.error.set('');
    if (this.mode() !== 'live') { this.error.set('Connectez-vous au backend MS3 avant de modifier un rendez-vous.'); return false; }
    const a = this.data.rendezVous.find(id);
    if (!a || a.statut === 'ANNULE' || a.statut === 'HONORE' || !motif.trim()) {
      this.error.set('Ce rendez-vous ne peut pas être modifié.'); return false;
    }
    if (slotId && slotId !== a.creneauId) {
      this.error.set('MS3 permet de modifier le motif, mais pas le créneau d’un rendez-vous existant.');
      return false;
    }
    this.busy.set(true);
    try {
      const updated = await firstValueFrom(this.rendezVousApi.updateApi(id, motif.trim()));
      this.data.rendezVous.update(id, updated);
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Modification MS3 impossible.');
      return false;
    } finally { this.busy.set(false); }
    this.data.notify(id, 'MODIFICATION'); return true;
  }
  async createSlot(medecinId: number, debut: string, fin: string): Promise<boolean> {
    this.error.set('');
    if (this.mode() !== 'live') { this.error.set('Connectez-vous au backend MS3 avant de créer un créneau.'); return false; }
    if (!this.doctors().some(d => d.id === medecinId && d.actif !== false) || !debut || !fin
      || new Date(debut).getTime() <= Date.now() || fin <= debut
      || this.slots().some(s => s.medecinId === medecinId && s.debut < fin && s.fin > debut)) {
      this.error.set('Choisissez un intervalle futur sans chevauchement.'); return false;
    }
    this.busy.set(true);
    try {
      const created = await firstValueFrom(this.medecinsApi.createSlotApi(medecinId, { debut, fin }));
      this.data.disponibilites.replace([...this.data.disponibilites.items(), created]);
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Création du créneau MS3 impossible.');
      return false;
    } finally { this.busy.set(false); }
    return true;
  }
  async changeAppointment(id: number, action: 'confirm' | 'cancel' | 'complete'): Promise<boolean> {
    this.error.set('');
    if (this.mode() !== 'live') { this.error.set('Connectez-vous au backend MS3 avant de modifier le rendez-vous.'); return false; }
    const a = this.data.rendezVous.find(id);
    if (!a || a.statut === 'ANNULE' || a.statut === 'HONORE' || (action === 'confirm' && a.statut !== 'RESERVE')
      || (action === 'complete' && a.statut !== 'CONFIRME')) {
      this.error.set('Ce changement de statut est indisponible.'); return false;
    }
    const status: Appointment['statut'] = action === 'confirm' ? 'CONFIRME' : action === 'cancel' ? 'ANNULE' : 'HONORE';
    this.busy.set(true);
    try {
      const updated = action === 'cancel'
        ? await firstValueFrom(this.rendezVousApi.cancelApi(id))
        : await firstValueFrom(this.rendezVousApi.statusApi(id, status));
      this.data.rendezVous.update(id, updated);
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Changement du rendez-vous MS3 impossible.');
      return false;
    } finally { this.busy.set(false); }
    if (action === 'cancel') this.data.disponibilites.update(a.creneauId, { disponible: true });
    this.data.notify(id, action === 'confirm' ? 'CONFIRMATION' : action === 'cancel' ? 'ANNULATION' : 'TERMINER');
    return true;
  }
}
