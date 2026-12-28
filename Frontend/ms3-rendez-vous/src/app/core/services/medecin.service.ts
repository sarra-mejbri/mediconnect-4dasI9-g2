import { Injectable, inject } from '@angular/core';
import { Doctor, Slot } from '../models/mediconnect.models';
import { DemoDataService } from '../data/demo-data.service';
import { ApiClient } from './api-client.service';
import { ResourceService } from './resource.service';

@Injectable({ providedIn: 'root' })
export class MedecinService extends ResourceService<Doctor> {
  constructor() { super(inject(DemoDataService).medecins, inject(ApiClient).resource<Doctor>('/api/doctors')); }
  createApi(value: Pick<Doctor, 'userId' | 'nom' | 'specialite' | 'ville'>) {
    return this.api.create(value as Omit<Doctor, 'id'>);
  }
  updateApi(id: number, value: Pick<Doctor, 'userId' | 'nom' | 'specialite' | 'ville'>) {
    return this.api.update(id, value);
  }
  deleteApi(id: number) { return this.api.remove(id); }
  slotsApi(id: number) { return this.api.getList<Slot>('/' + id + '/slots'); }
  createSlotApi(id: number, value: Pick<Slot, 'debut' | 'fin'>) {
    return this.api.postAction<Slot>('/' + id + '/slots', value);
  }
}
