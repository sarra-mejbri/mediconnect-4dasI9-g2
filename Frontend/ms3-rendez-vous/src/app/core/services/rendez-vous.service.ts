import { Injectable, inject } from '@angular/core';
import { Appointment } from '../models/mediconnect.models';
import { DemoDataService } from '../data/demo-data.service';
import { ApiClient } from './api-client.service';
import { ResourceService } from './resource.service';

@Injectable({ providedIn: 'root' })
export class RendezVousService extends ResourceService<Appointment> {
  constructor() { super(inject(DemoDataService).rendezVous, inject(ApiClient).resource<Appointment>('/api/appointments')); }
  reserveApi(creneauId: number, patientId: string, motif: string) {
    return this.api.postAction<Appointment>('', { creneauId, patientId, motif });
  }
  statusApi(id: number, statut: Appointment['statut']) {
    return this.api.patchAction<Appointment>('/' + id + '/status', { statut });
  }
  cancelApi(id: number) { return this.api.patchAction<Appointment>('/' + id + '/cancel'); }
  updateApi(id: number, motif: string) { return this.api.update(id, { motif }); }
}
