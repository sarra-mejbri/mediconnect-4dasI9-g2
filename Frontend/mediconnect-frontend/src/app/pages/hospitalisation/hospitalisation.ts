import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Admission, AlerteHospitalisation, Chambre, Sejour, Sortie } from '../../models/hospitalisation';
import { HospitalisationService } from '../../services/hospitalisation-service';
import { AuthService } from '../../services/auth-service';
import { messageErreur } from '../../services/erreur';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { PageTitle } from '../../components/page-title/page-title';
import { AnnuaireService } from '../../services/annuaire-service';

@Component({
  selector: 'app-hospitalisation',
  imports: [DatePipe, FormsModule, StatusBadge, PageTitle],
  templateUrl: './hospitalisation.html',
  styleUrl: './hospitalisation.css',
})
export class Hospitalisation implements OnInit {
  private hospitalisationService = inject(HospitalisationService);
  auth = inject(AuthService);
  annuaire = inject(AnnuaireService);

  erreur = signal('');
  message = signal('');

  admissions = signal<Admission[]>([]);
  filtreStatut = signal('');
  chambresDisponibles = signal<Chambre[]>([]);
  alertes = signal<AlerteHospitalisation[]>([]);
  peutGerer = computed(() => this.auth.hasRole('MEDECIN', 'ADMIN'));

  enCours = computed(() => this.admissions().filter((a) => a.statut === 'EN_COURS').length);

  // Nouvelle admission
  formulaireOuvert = signal(false);
  nouvelle: Admission = this.admissionVide();

  // Admission selectionnee
  admissionChoisie = signal<Admission | null>(null);
  sejours = signal<Sejour[]>([]);
  sortie = signal<Sortie | null>(null);
  chambreId: number | null = null;
  nouvelleSortie: Sortie = { type: 'DOMICILE', observation: '' };

  ngOnInit(): void {
    this.chargerAdmissions();
    this.chargerChambres();
    if (this.peutGerer()) this.chargerAlertes();
  }

  chargerAdmissions(): void {
    const patientId = this.auth.isPatient() ? this.auth.patientId() : undefined;
    this.hospitalisationService.getAdmissions(patientId, this.filtreStatut() || undefined).subscribe({
      next: (liste) => this.admissions.set(liste.sort((a, b) => (b.dateAdmission ?? '').localeCompare(a.dateAdmission ?? ''))),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  creerAdmission(): void {
    this.hospitalisationService.creerAdmission(this.nouvelle).subscribe({
      next: () => {
        this.message.set(`${this.annuaire.nomPatient(this.nouvelle.patientId)} est admis(e).`);
        this.formulaireOuvert.set(false);
        this.nouvelle = this.admissionVide();
        this.chargerAdmissions();
        this.chargerAlertes(); // MS6 marque les alertes du patient admis comme traitees
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  // Ouvre le formulaire deja rempli : le medecin verifie puis valide
  admettreDepuisAlerte(alerte: AlerteHospitalisation): void {
    this.nouvelle = {
      ...this.admissionVide(),
      patientId: alerte.patientId,
      type: 'URGENCE',
      motif: "Résultat d'analyse critique",
    };
    this.formulaireOuvert.set(true);
  }

  ignorerAlerte(alerte: AlerteHospitalisation): void {
    this.hospitalisationService.ignorerAlerte(alerte.id).subscribe({
      next: () => {
        this.message.set(`Alerte de ${this.annuaire.nomPatient(alerte.patientId)} ignorée.`);
        this.chargerAlertes();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  annulerAdmission(): void {
    this.nouvelle = this.admissionVide();
    this.formulaireOuvert.set(false);
  }

  choisirAdmission(admission: Admission): void {
    if (this.admissionChoisie()?.id === admission.id) {
      this.admissionChoisie.set(null);
      return;
    }
    this.admissionChoisie.set(admission);
    this.chambreId = null;
    this.nouvelleSortie = { type: 'DOMICILE', observation: '' };
    this.chargerDetail(admission.id!);
  }

  affecterChambre(): void {
    const admission = this.admissionChoisie();
    if (!admission || !this.chambreId) return;
    this.hospitalisationService.affecterChambre(admission.id!, this.chambreId).subscribe({
      next: () => {
        this.message.set('Chambre affectée.');
        this.chargerDetail(admission.id!);
        this.chargerChambres();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  enregistrerSortie(): void {
    const admission = this.admissionChoisie();
    if (!admission) return;
    this.hospitalisationService.enregistrerSortie(admission.id!, this.nouvelleSortie).subscribe({
      next: () => {
        this.message.set('Sortie du patient enregistrée.');
        this.admissionChoisie.set({ ...admission, statut: 'TERMINE' });
        this.chargerDetail(admission.id!);
        this.chargerAdmissions();
        this.chargerChambres();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerDetail(admissionId: number): void {
    this.hospitalisationService.getSejours(admissionId).subscribe({
      // La chambre la plus recente en premier
      next: (liste) => this.sejours.set([...liste].sort((a, b) => (b.dateDebut ?? '').localeCompare(a.dateDebut ?? ''))),
      error: () => this.sejours.set([]),
    });
    this.hospitalisationService.getSortie(admissionId).subscribe({
      next: (s) => this.sortie.set(s),
      error: () => this.sortie.set(null), // 404 = patient encore hospitalise
    });
  }

  private chargerAlertes(): void {
    this.hospitalisationService.getAlertes().subscribe({
      next: (liste) => this.alertes.set(liste),
      error: () => this.alertes.set([]),
    });
  }

  private chargerChambres(): void {
    this.hospitalisationService.getChambresDisponibles().subscribe({
      next: (liste) => this.chambresDisponibles.set(liste),
      error: () => this.chambresDisponibles.set([]),
    });
  }

  private admissionVide(): Admission {
    return { patientId: '', medecinId: this.auth.medecinId(), motif: '', type: 'PROGRAMMEE' };
  }
}
