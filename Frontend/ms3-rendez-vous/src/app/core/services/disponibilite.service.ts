import { Injectable, inject } from '@angular/core';
import { Slot } from '../models/mediconnect.models';
import { DemoDataService } from '../data/demo-data.service';
import { ApiClient } from './api-client.service';
import { ResourceService } from './resource.service';

@Injectable({ providedIn: 'root' })
export class DisponibiliteService extends ResourceService<Slot> {
  constructor() { super(inject(DemoDataService).disponibilites, inject(ApiClient).resource<Slot>('/api/slots')); }
  updateApi(id: number, value: Pick<Slot, 'debut' | 'fin'>) { return this.api.update(id, value); }
  deleteApi(id: number) { return this.api.remove(id); }
}
