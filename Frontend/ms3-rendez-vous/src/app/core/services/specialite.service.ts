import { Injectable, effect, inject } from '@angular/core';
import { Specialty } from '../models/mediconnect.models';
import { DemoDataService } from '../data/demo-data.service';
import { ApiClient } from './api-client.service';
import { ResourceService } from './resource.service';

@Injectable({ providedIn: 'root' })
export class SpecialiteService extends ResourceService<Specialty> {
  constructor() {
    const data = inject(DemoDataService);
    super(data.specialites, inject(ApiClient).resource<Specialty>('/api/specialties'));
    const storageKey = 'mediconnect-ms3-specialties-v3';
    const defaults: Specialty[] = [
      { id: 1, libelle: 'Médecine générale', actif: true },
      { id: 2, libelle: 'Cardiologie', actif: true },
      { id: 3, libelle: 'Dermatologie', actif: true },
      { id: 4, libelle: 'Pédiatrie', actif: true },
      { id: 5, libelle: 'Gynécologie-obstétrique', actif: true },
      { id: 6, libelle: 'Neurologie', actif: true },
      { id: 7, libelle: 'Ophtalmologie', actif: true },
      { id: 8, libelle: 'ORL', actif: true },
      { id: 9, libelle: 'Endocrinologie', actif: true },
      { id: 10, libelle: 'Psychiatrie', actif: true },
    ];
    try {
      const saved = window.localStorage.getItem(storageKey);
      if (saved !== null) {
        const parsed = JSON.parse(saved) as { version?: number; items?: Specialty[] };
        if (parsed.version === 3 && Array.isArray(parsed.items)) data.specialites.replace(parsed.items);
      } else {
        // Migrate catalogues created by earlier builds. v1 could persist an
        // empty list when MS3 cleared its in-memory cache, so fill missing defaults.
        const v2 = window.localStorage.getItem('mediconnect-ms3-specialties-v2');
        const v1 = window.localStorage.getItem('mediconnect-ms3-specialties-v1');
        let migrated: Specialty[] = [];
        if (v2) {
          const parsed = JSON.parse(v2) as { version?: number; items?: Specialty[] };
          if (parsed.version === 2 && Array.isArray(parsed.items)) migrated = parsed.items;
        } else if (v1) {
          const parsed = JSON.parse(v1) as Specialty[];
          if (Array.isArray(parsed)) migrated = parsed;
        }
        const merged = [...migrated];
        let nextId = Math.max(0, ...merged.map(item => Number(item.id) || 0));
        for (const specialty of defaults) {
          if (!merged.some(item => item.libelle.trim().toLocaleLowerCase('fr') === specialty.libelle.toLocaleLowerCase('fr'))) {
            merged.push({ ...specialty, id: ++nextId });
          }
        }
        data.specialites.replace(merged);
      }
      effect(() => window.localStorage.setItem(storageKey, JSON.stringify({ version: 3, items: data.specialites.items() })));
    } catch {
      // Keep the in-memory catalogue usable if browser storage is blocked.
    }
  }
}
