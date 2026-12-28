import { Injectable, effect, inject } from '@angular/core';
import { Patient } from '../models/mediconnect.models';
import { DemoDataService } from '../data/demo-data.service';
import { ApiClient } from './api-client.service';
import { ResourceService } from './resource.service';

@Injectable({ providedIn: 'root' })
export class PatientService extends ResourceService<Patient> {
  constructor() {
    const data = inject(DemoDataService);
    super(data.patients, inject(ApiClient).resource<Patient>('/api/patients'));
    const storageKey = 'mediconnect-ms3-patients-v1';
    try {
      const saved = window.localStorage.getItem(storageKey);
      if (saved !== null) {
        const parsed = JSON.parse(saved) as Patient[];
        if (Array.isArray(parsed)) data.patients.replace(parsed);
      } else {
        data.patients.replace([
          { id: 'patient-1', nom: 'Amina Exemple', email: 'amina.exemple@example.com', actif: true },
          { id: 'patient-2', nom: 'Youssef Exemple', email: 'youssef.exemple@example.com', actif: true },
          { id: 'patient-3', nom: 'Inès Exemple', email: 'ines.exemple@example.com', actif: true },
          { id: 'patient-4', nom: 'Sami Exemple', email: 'sami.exemple@example.com', actif: false },
        ]);
      }
      effect(() => window.localStorage.setItem(storageKey, JSON.stringify(data.patients.items())));
    } catch {
      // Keep the in-memory list usable when browser storage is blocked.
    }
  }
}
