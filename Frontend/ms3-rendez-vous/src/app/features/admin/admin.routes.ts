import { Routes } from '@angular/router';
import { RouteMarker } from '../../core/routing/route-marker.component';

export const ADMIN_ROUTES: Routes = [
  { path: '', pathMatch: 'full', component: RouteMarker, data: { view: 'overview' } },
  { path: 'dashboard', component: RouteMarker, data: { view: 'overview' } },
  { path: 'gestion-medecins', component: RouteMarker, data: { view: 'doctors' } },
  { path: 'gestion-patients', component: RouteMarker, data: { view: 'patients' } },
  { path: 'specialites', component: RouteMarker, data: { view: 'specialties' } },
  { path: 'suivi-rendez-vous', component: RouteMarker, data: { view: 'appointments' } },
  { path: 'suivi-paiements', component: RouteMarker, data: { view: 'payments' } },
  { path: 'notifications', component: RouteMarker, data: { view: 'notifications' } },
  { path: '**', redirectTo: 'dashboard' },
];
