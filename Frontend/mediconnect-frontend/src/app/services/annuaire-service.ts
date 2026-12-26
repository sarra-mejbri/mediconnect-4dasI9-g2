import { Injectable, inject } from '@angular/core';
import { AuthService } from './auth-service';

export interface Personne {
  code: string;
  nom: string;
}

// Les microservices ne stockent que des codes (P001, M001) : pas de service "utilisateurs" dans le projet.
// Ce petit annuaire de demonstration permet d'afficher des noms au lieu des codes.
@Injectable({
  providedIn: 'root',
})
export class AnnuaireService {
  private auth = inject(AuthService);

  readonly patients: Personne[] = [
    { code: 'P001', nom: 'Amira Trabelsi' },
    { code: 'P002', nom: 'Youssef Gharbi' },
    { code: 'P003', nom: 'Leila Mansour' },
    { code: 'P004', nom: 'Karim Haddad' },
    { code: 'P005', nom: 'Nour Jaziri' },
  ];

  readonly medecins: Personne[] = [
    { code: 'M001', nom: 'Dr Sami Ben Ali' },
    { code: 'M002', nom: 'Dr Ines Chaabane' },
    { code: 'M003', nom: 'Dr Mehdi Karoui' },
  ];

  nomPatient(code: string | null | undefined): string {
    if (code && code === this.auth.patientId()) return 'Vous';
    return this.patients.find((p) => p.code === code)?.nom ?? 'Patient';
  }

  nomMedecin(code: string | null | undefined): string {
    return this.medecins.find((m) => m.code === code)?.nom ?? 'Votre médecin';
  }

  initiales(nom: string): string {
    return nom
      .replace(/^Dr\s+/, '')
      .split(' ')
      .filter((mot) => mot.length > 0)
      .slice(0, 2)
      .map((mot) => mot[0].toUpperCase())
      .join('');
  }
}
