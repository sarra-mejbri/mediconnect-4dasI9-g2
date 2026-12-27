import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable, forkJoin } from 'rxjs';
import { Medicament, Pharmacie, Reservation, StatutReservation, Stock } from '../../models/medicament';
import { MedicamentService } from '../../services/medicament-service';
import { AuthService } from '../../services/auth-service';
import { AnnuaireService } from '../../services/annuaire-service';
import { messageErreur } from '../../services/erreur';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { PageTitle } from '../../components/page-title/page-title';

type Onglet = 'stock' | 'reservations' | 'medicaments' | 'pharmacies';

// Formulaire de stock : avec "stock" on modifie, sans on ajoute
interface FormStock {
  stock: Stock | null;
  medicamentId: number | null;
  pharmacieId: number | null;
  quantite: number;
  seuilAlerte: number;
}

@Component({
  selector: 'app-medicaments',
  imports: [DatePipe, FormsModule, StatusBadge, PageTitle],
  templateUrl: './medicaments.html',
  styleUrl: './medicaments.css',
})
export class Medicaments implements OnInit {
  private medicamentService = inject(MedicamentService);
  auth = inject(AuthService);
  annuaire = inject(AnnuaireService);

  // Pharmacien / admin : gestion. Autres : recherche et reservation.
  vuePro = computed(() => this.auth.hasRole('PHARMACIEN', 'ADMIN'));
  peutReserver = computed(() => this.auth.hasRole('PATIENT'));
  estAdmin = computed(() => this.auth.hasRole('ADMIN'));

  erreur = signal('');
  message = signal('');

  medicaments = signal<Medicament[]>([]);
  pharmacies = signal<Pharmacie[]>([]);
  stocks = signal<Stock[]>([]); // stocks de toutes les pharmacies
  reservations = signal<Reservation[]>([]);

  // ----- Recherche (patient) -----
  recherche = signal('');
  medicamentsFiltres = computed(() => {
    const texte = this.recherche().trim().toLowerCase();
    return this.medicaments().filter((m) => m.nom.toLowerCase().includes(texte));
  });
  // Nombre de boites par medicament, toutes pharmacies confondues
  totaux = computed(() => {
    const totaux: Record<number, number> = {};
    for (const s of this.stocks()) totaux[s.medicament.id] = (totaux[s.medicament.id] ?? 0) + s.quantite;
    return totaux;
  });
  medicamentChoisi = signal<Medicament | null>(null);
  disponibilites = computed(() =>
    this.stocks().filter((s) => s.medicament.id === this.medicamentChoisi()?.id && s.quantite > 0),
  );
  quantites: Record<number, number> = {}; // une quantite par stock (donc par pharmacie)

  // ----- Gestion (pharmacien) -----
  onglet = signal<Onglet>('stock');
  pharmacieFiltre = signal<number | null>(null);
  stocksFiltres = computed(() =>
    this.stocks().filter((s) => !this.pharmacieFiltre() || s.pharmacie.id === this.pharmacieFiltre()),
  );
  alertes = computed(() => this.stocks().filter((s) => s.quantite <= s.seuilAlerte).length);
  formStock = signal<FormStock | null>(null);
  formMedicament = signal<Partial<Medicament> | null>(null);
  formPharmacie = signal<Partial<Pharmacie> | null>(null);
  aPreparer = computed(() => this.reservations().filter((r) => r.statut === 'EN_ATTENTE').length);

  ngOnInit(): void {
    this.chargerCatalogue();
    this.chargerReservations();
  }

  private chargerCatalogue(): void {
    this.medicamentService.getMedicaments().subscribe({
      next: (liste) => this.medicaments.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    this.medicamentService.getPharmacies().subscribe({
      next: (liste) => {
        this.pharmacies.set(liste);
        this.chargerStocks();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  choisirMedicament(m: Medicament): void {
    this.medicamentChoisi.set(this.medicamentChoisi()?.id === m.id ? null : m);
    this.quantites = {};
  }

  reserver(stock: Stock): void {
    this.message.set('');
    this.medicamentService.reserver(stock.id, this.auth.patientId(), this.quantites[stock.id] || 1).subscribe({
      next: () => {
        this.message.set(`Votre réservation de ${stock.medicament.nom} à ${stock.pharmacie.nom} est enregistrée.`);
        this.medicamentChoisi.set(null);
        this.chargerStocks();
        this.chargerReservations();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  // Patient : annule sa propre reservation (MS1 remet la quantite en stock)
  annuler(reservation: Reservation): void {
    this.erreur.set('');
    this.message.set('');
    this.changerStatut(reservation, 'ANNULEE', `Votre réservation de ${reservation.stock.medicament.nom} est annulée.`);
  }

  changerStatut(reservation: Reservation, statut: StatutReservation, confirmation = ''): void {
    this.medicamentService.changerStatut(reservation.id, statut).subscribe({
      next: () => {
        if (confirmation) this.message.set(confirmation);
        this.chargerReservations();
        this.chargerStocks(); // une annulation rend la quantite au stock
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  // Les formulaires s'ouvrent en haut de la page
  remonter(): void {
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  // ----- Stock -----
  ajouterStock(): void {
    this.formStock.set({ stock: null, medicamentId: null, pharmacieId: this.pharmacieFiltre(), quantite: 1, seuilAlerte: 10 });
  }

  modifierStock(s: Stock): void {
    this.formStock.set({
      stock: s,
      medicamentId: s.medicament.id,
      pharmacieId: s.pharmacie.id,
      quantite: s.quantite,
      seuilAlerte: s.seuilAlerte,
    });
  }

  enregistrerStock(f: FormStock): void {
    if (!f.stock && this.stocks().some((s) => s.medicament.id === f.medicamentId && s.pharmacie.id === f.pharmacieId)) {
      this.message.set('');
      this.erreur.set('Ce médicament est déjà en stock dans cette pharmacie : modifiez sa quantité.');
      return;
    }
    const requete = f.stock
      ? this.medicamentService.modifierStock({ ...f.stock, quantite: f.quantite, seuilAlerte: f.seuilAlerte })
      : this.medicamentService.ajouterStock(f.pharmacieId!, f.medicamentId!, f.quantite, f.seuilAlerte);
    this.executer(requete, 'Le stock est enregistré.', () => this.formStock.set(null));
  }

  supprimerStock(s: Stock): void {
    if (!confirm(`Retirer ${s.medicament.nom} du stock de ${s.pharmacie.nom} ? Ses réservations seront aussi supprimées.`)) return;
    this.executer(this.medicamentService.supprimerStock(s.id), 'Le stock est supprimé.', () => this.formStock.set(null));
  }

  // ----- Medicaments -----
  enregistrerMedicament(m: Partial<Medicament>): void {
    this.executer(this.medicamentService.enregistrerMedicament(m), `${m.nom} est enregistré.`, () => this.formMedicament.set(null));
  }

  supprimerMedicament(m: Medicament): void {
    if (!confirm(`Supprimer ${m.nom} ${m.dosage} ? Ses stocks et ses réservations seront aussi supprimés.`)) return;
    this.executer(this.medicamentService.supprimerMedicament(m.id), `${m.nom} est supprimé.`, () => this.formMedicament.set(null));
  }

  // ----- Pharmacies (admin) -----
  enregistrerPharmacie(p: Partial<Pharmacie>): void {
    this.executer(this.medicamentService.enregistrerPharmacie(p), `${p.nom} est enregistrée.`, () => this.formPharmacie.set(null));
  }

  supprimerPharmacie(p: Pharmacie): void {
    if (!confirm(`Supprimer ${p.nom} ? Ses stocks et leurs réservations seront aussi supprimés.`)) return;
    this.executer(this.medicamentService.supprimerPharmacie(p.id), `${p.nom} est supprimée.`, () => {
      this.formPharmacie.set(null);
      this.pharmacieFiltre.set(null);
    });
  }

  // Envoie la requete, affiche le resultat et recharge les listes
  private executer(requete: Observable<unknown>, confirmation: string, terminer: () => void): void {
    this.erreur.set('');
    this.message.set('');
    requete.subscribe({
      next: () => {
        this.message.set(confirmation);
        terminer();
        this.chargerCatalogue();
        this.chargerReservations();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerStocks(): void {
    const requetes = this.pharmacies().map((p) => this.medicamentService.getStocksPharmacie(p.id));
    if (requetes.length === 0) {
      this.stocks.set([]);
      return;
    }
    forkJoin(requetes).subscribe({
      next: (listes: Stock[][]) => this.stocks.set(listes.flat()),
      error: (e: unknown) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerReservations(): void {
    const requete = this.vuePro()
      ? this.medicamentService.getReservations()
      : this.medicamentService.getReservationsPatient(this.auth.patientId());
    requete.subscribe({
      next: (liste) => this.reservations.set(liste.sort((a, b) => b.creeLe.localeCompare(a.creeLe))),
      error: () => this.reservations.set([]),
    });
  }
}
