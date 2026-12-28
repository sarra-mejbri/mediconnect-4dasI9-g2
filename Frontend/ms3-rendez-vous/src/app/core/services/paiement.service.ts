import { Injectable, inject } from '@angular/core';
import { Payment } from '../models/mediconnect.models';
import { DemoDataService } from '../data/demo-data.service';
import { ApiClient } from './api-client.service';
import { ResourceService } from './resource.service';

@Injectable({ providedIn: 'root' })
export class PaiementService extends ResourceService<Payment> {
  constructor() { super(inject(DemoDataService).paiements, inject(ApiClient).resource<Payment>('/api/payments')); }
}
