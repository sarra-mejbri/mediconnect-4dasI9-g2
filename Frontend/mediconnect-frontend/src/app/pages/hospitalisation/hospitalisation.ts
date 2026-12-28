import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { Admission, AlerteHospitalisation, Chambre, ChambreSaisie, Sejour, Sortie } from '../../models/hospitalisation';
import { HospitalisationService } from '../../services/hospitalisation-service';
import { RendezVousService } from '../../services/rendez-vous-service';
import { AuthService } from '../../services/auth-service';
import { messageErreur } from '../../services/erreur';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { PageTitle } from '../../components/page-title/page-title';
import { AnnuaireService } from '../../services/annuaire-service';

// Creneau libre de MS3, avec le nom du medecin pour l'affichage
interface CreneauSuivi {
  id: number;
  debut: string;
  medecin: string;
}

@Component({
  selector: 'app-hospitalisation',
  imports: [DatePipe, FormsModule, StatusBadge, PageTitle],
  templateUrl: './hospitalisation.html',
  styleUrl: './hospitalisation.css',
})
export class Hospitalisation implements OnInit {
  private hospitalisationService = inject(HospitalisationService);
  private rendezVousService = inject(RendezVousService);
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

  // Onglet Chambres (admin)
  onglet = signal<'admissions' | 'chambres'>('admissions');
  chambres = signal<Chambre[]>([]);
  chambresOccupees = computed(() => {
    const libres = new Set(this.chambresDisponibles().map((c) => c.id));
    return new Set(this.chambres().map((c) => c.id).filter((id) => !libres.has(id)));
  });
  formulaireChambreOuvert = signal(false);
  chambreModifiee = signal<Chambre | null>(null); // null = creation
  chambreSaisie: ChambreSaisie = this.chambreVide();

  // Nouvelle admission
  formulaireOuvert = signal(false);
  nouvelle: Admission = this.admissionVide();

  // Admission selectionnee
  admissionChoisie = signal<Admission | null>(null);
  sejours = signal<Sejour[]>([]);
  sortie = signal<Sortie | null>(null);
  chambreId: number | null = null;
  nouvelleSortie: Sortie = this.sortieVide();

  // Rendez-vous de suivi (creneaux libres de MS3)
  creneaux = signal<CreneauSuivi[]>([]);
  creneauSuiviId: number | null = null;

  ngOnInit(): void {
    this.chargerAdmissions();
    this.chargerChambres();
    if (this.peutGerer()) {
      this.chargerAlertes();
      this.chargerCreneaux();
    }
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
    this.nouvelleSortie = this.sortieVide();
    this.creneauSuiviId = null;
    if (this.peutGerer()) this.chargerCreneaux();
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
    this.effacerMessages();
    this.hospitalisationService.enregistrerSortie(admission.id!, this.nouvelleSortie).subscribe({
      next: (s) => {
        // MS6 garde la sortie meme si MS3 n'a pas pu reserver
        if (this.nouvelleSortie.creneauId && s.statutRendezVous !== 'PLANIFIE') {
          this.message.set('Sortie du patient enregistrée.');
          this.erreur.set("Le rendez-vous de suivi n'a pas pu être réservé : il reste à planifier.");
        } else {
          this.message.set(
            s.statutRendezVous === 'PLANIFIE'
              ? 'Sortie du patient enregistrée et rendez-vous de suivi réservé.'
              : 'Sortie du patient enregistrée.',
          );
        }
        this.chargerCreneaux();
        this.admissionChoisie.set({ ...admission, statut: 'TERMINE' });
        this.chargerDetail(admission.id!);
        this.chargerAdmissions();
        this.chargerChambres();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  // Sortie deja enregistree sans rendez-vous (pas de creneau choisi, ou MS3 arrete)
  planifierSuivi(sortie: Sortie): void {
    const admission = this.admissionChoisie();
    if (!admission || !this.creneauSuiviId) return;
    this.effacerMessages();
    const donnees: Sortie = { type: sortie.type, observation: sortie.observation, creneauId: this.creneauSuiviId };
    this.hospitalisationService.modifierSortie(admission.id!, donnees).subscribe({
      next: (s) => {
        this.sortie.set(s);
        this.creneauSuiviId = null;
        if (s.statutRendezVous === 'PLANIFIE') this.message.set('Rendez-vous de suivi réservé.');
        else this.erreur.set("Le rendez-vous de suivi n'a pas pu être réservé : il reste à planifier.");
        this.chargerCreneaux();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  ouvrirChambres(): void {
    this.onglet.set('chambres');
    this.chargerToutesLesChambres();
  }

  nouvelleChambre(): void {
    this.chambreModifiee.set(null);
    this.chambreSaisie = this.chambreVide();
    this.formulaireChambreOuvert.set(true);
  }

  modifierChambre(chambre: Chambre): void {
    this.chambreModifiee.set(chambre);
    this.chambreSaisie = { numero: chambre.numero, service: chambre.service, type: chambre.type };
    this.formulaireChambreOuvert.set(true);
  }

  enregistrerChambre(): void {
    this.effacerMessages();
    const chambre = this.chambreModifiee();
    const requete = chambre
      ? this.hospitalisationService.modifierChambre(chambre.id, this.chambreSaisie)
      : this.hospitalisationService.creerChambre(this.chambreSaisie);
    requete.subscribe({
      next: (c) => {
        this.message.set(`Chambre ${c.numero} ${chambre ? 'modifiée' : 'ajoutée'}.`);
        this.formulaireChambreOuvert.set(false);
        this.chargerToutesLesChambres();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  supprimerChambre(chambre: Chambre): void {
    if (!confirm(`Supprimer la chambre ${chambre.numero} (${chambre.service}) ?`)) return;
    this.effacerMessages();
    this.hospitalisationService.supprimerChambre(chambre.id).subscribe({
      next: () => {
        this.message.set(`Chambre ${chambre.numero} supprimée.`);
        if (this.chambreModifiee()?.id === chambre.id) this.formulaireChambreOuvert.set(false);
        this.chargerToutesLesChambres();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private effacerMessages(): void {
    this.erreur.set('');
    this.message.set('');
  }

  private chargerToutesLesChambres(): void {
    this.hospitalisationService.getChambres().subscribe({
      next: (liste) => this.chambres.set([...liste].sort((a, b) => a.numero.localeCompare(b.numero, 'fr', { numeric: true }))),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    this.chargerChambres();
  }

  // MS3 arrete : liste vide, la sortie reste possible sans rendez-vous
  private chargerCreneaux(): void {
    this.rendezVousService
      .getMedecins()
      .pipe(
        switchMap((medecins) =>
          medecins.length === 0
            ? of([])
            : forkJoin(
                medecins.map((m) =>
                  this.rendezVousService.getCreneaux(m.id).pipe(
                    map((liste) =>
                      liste
                        .filter((c) => c.disponible && new Date(c.debut) > new Date())
                        .map((c): CreneauSuivi => ({ id: c.id, debut: c.debut, medecin: m.nom })),
                    ),
                  ),
                ),
              ),
        ),
        map((listes) => listes.flat().sort((a, b) => a.debut.localeCompare(b.debut))),
        catchError(() => of<CreneauSuivi[]>([])),
      )
      .subscribe((liste) => this.creneaux.set(liste));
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

  private chambreVide(): ChambreSaisie {
    return { numero: '', service: '', type: 'SIMPLE' };
  }

  private sortieVide(): Sortie {
    return { type: 'DOMICILE', observation: '', creneauId: null };
  }

  private admissionVide(): Admission {
    return { patientId: '', medecinId: this.auth.medecinId(), motif: '', type: 'PROGRAMMEE' };
  }
}
