import { Routes } from '@angular/router';
import { authGuard } from './guards/auth-guard';
import { Shell } from './layout/shell/shell';
import { Login } from './pages/login/login';
import { Home } from './pages/home/home';
import { Medicaments } from './pages/medicaments/medicaments';
import { Analyses } from './pages/analyses/analyses';
import { RendezVous } from './pages/rendez-vous/rendez-vous';
import { TraitementList } from './pages/traitement-list/traitement-list';
import { DetailTraitement } from './pages/detail-traitement/detail-traitement';
import { Gardes } from './pages/gardes/gardes';
import { Hospitalisation } from './pages/hospitalisation/hospitalisation';
import { Predictions } from './pages/predictions/predictions';

// data.roles : roles autorises (sinon tous les utilisateurs connectes)
export const routes: Routes = [
  { path: 'login', component: Login },
  {
    // Toutes les pages connectees s'affichent dans le Shell (menu lateral admin / fond illustre)
    path: '',
    component: Shell,
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    children: [
      { path: 'home', component: Home },
      { path: 'medicaments', component: Medicaments },
      { path: 'analyses', component: Analyses },
      { path: 'rendez-vous', component: RendezVous },
      { path: 'traitements', component: TraitementList, data: { roles: ['PATIENT', 'MEDECIN', 'ADMIN'] } },
      { path: 'traitements/:id', component: DetailTraitement, data: { roles: ['PATIENT', 'MEDECIN', 'ADMIN'] } },
      { path: 'gardes', component: Gardes },
      { path: 'hospitalisation', component: Hospitalisation },
      { path: 'predictions', component: Predictions, data: { roles: ['MEDECIN', 'PHARMACIEN', 'ADMIN'] } },
      { path: '', redirectTo: 'home', pathMatch: 'full' },
    ],
  },
  { path: '**', redirectTo: 'home' },
];
