import { Routes } from '@angular/router';
import { RouteMarker } from '../../core/routing/route-marker.component';

export const PATIENT_ROUTES: Routes = [
  { path: '', pathMatch: 'full', component: RouteMarker, data: { view: 'overview' } },
  { path: 'dashboard', component: RouteMarker, data: { view: 'overview' } },
  { path: 'orientation', component: RouteMarker, data: { view: 'intake' } },
  { path: 'teleconsultation', component: RouteMarker, data: { view: 'teleconsultation' } },
  { path: 'mes-rendez-vous', component: RouteMarker, data: { view: 'appointments' } },
  { path: 'recherche-medecins', component: RouteMarker, data: { view: 'doctors' } },
  { path: 'paiements', component: RouteMarker, data: { view: 'payments' } },
  { path: 'notifications', component: RouteMarker, data: { view: 'notifications' } },
  { path: '**', redirectTo: 'dashboard' },
];
