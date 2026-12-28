import { Routes } from '@angular/router';
import { RouteMarker } from '../../core/routing/route-marker.component';

export const MEDECIN_ROUTES: Routes = [
  { path: '', pathMatch: 'full', component: RouteMarker, data: { view: 'overview' } },
  { path: 'dashboard', component: RouteMarker, data: { view: 'overview' } },
  { path: 'agenda-creneaux', component: RouteMarker, data: { view: 'slots' } },
  { path: 'consultations-rdv', component: RouteMarker, data: { view: 'appointments' } },
  { path: 'teleconsultation', component: RouteMarker, data: { view: 'teleconsultation' } },
  { path: 'dossiers-patients', component: RouteMarker, data: { view: 'patients' } },
  { path: 'notifications', component: RouteMarker, data: { view: 'notifications' } },
  { path: '**', redirectTo: 'dashboard' },
];
