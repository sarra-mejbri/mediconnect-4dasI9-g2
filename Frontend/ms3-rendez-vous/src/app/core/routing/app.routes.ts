import { Routes } from '@angular/router';
import { authGuard } from '../guards/auth.guard';
import { roleGuard } from '../guards/role.guard';
import { UnauthorizedComponent } from '../../features/public/unauthorized.component';
import { RouteMarker } from './route-marker.component';
export { RouteMarker } from './route-marker.component';

export type View =
  | 'overview'
  | 'appointments'
  | 'slots'
  | 'doctors'
  | 'patients'
  | 'specialties'
  | 'payments'
  | 'intake'
  | 'teleconsultation'
  | 'notifications';
export const paths: Record<View, string> = {
  overview: '',
  appointments: 'rendez-vous',
  slots: 'disponibilites',
  doctors: 'medecins',
  patients: 'patients',
  specialties: 'specialites',
  payments: 'paiements',
  intake: 'orientation',
  teleconsultation: 'teleconsultation',
  notifications: 'notifications',
};
const compatibilityRoutes: Routes = Object.entries(paths).map(([view, path]) => ({
  path,
  pathMatch: 'full',
  component: RouteMarker,
  data: { view },
}));

export const routes: Routes = [
  ...compatibilityRoutes,
  {
    path: 'patient',
    canActivate: [authGuard, roleGuard],
    data: { role: 'PATIENT' },
    loadChildren: () =>
      import('../../features/patient/patient.routes').then((module) => module.PATIENT_ROUTES),
  },
  {
    path: 'medecin',
    canActivate: [authGuard, roleGuard],
    data: { role: 'MEDECIN' },
    loadChildren: () =>
      import('../../features/medecin/medecin.routes').then((module) => module.MEDECIN_ROUTES),
  },
  {
    path: 'admin',
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADMIN' },
    loadChildren: () =>
      import('../../features/admin/admin.routes').then((module) => module.ADMIN_ROUTES),
  },
  { path: 'unauthorized', component: UnauthorizedComponent },
];
