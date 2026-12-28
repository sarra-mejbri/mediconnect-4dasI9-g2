import { Injectable, computed, inject } from '@angular/core';
import { DemoDataService } from '../data/demo-data.service';
import { ApiClient } from './api-client.service';
import { Teleconsultation } from '../models/mediconnect.models';

@Injectable({ providedIn: 'root' })
class VideoApi {
  readonly api = inject(ApiClient).resource<Teleconsultation>('/api/teleconsultations');
}
@Injectable({ providedIn: 'root' })
export class TeleconsultationService {
  private readonly data = inject(DemoDataService);
  readonly api = inject(VideoApi).api;
  readonly items = computed<Teleconsultation[]>(() => this.data.rendezVous.items()
    .filter(a => a.modeConsultation === 'EN_LIGNE' && a.statut !== 'ANNULE')
    .map(a => ({ id: a.id, appointmentId: a.id, patientId: a.patientId, medecinId: a.medecinId,
      statut: a.statut === 'HONORE' ? 'TERMINEE' : 'EN_ATTENTE' })));
}
