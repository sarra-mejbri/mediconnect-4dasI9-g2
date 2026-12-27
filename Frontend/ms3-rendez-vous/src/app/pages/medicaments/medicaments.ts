import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { Medicament, Pharmacie, Reservation, StatutReservation, Stock } from '../../models/medicament';
import { MedicamentService } from '../../services/medicament-service';
import { AuthService } from '../../services/auth-service';
import { AnnuaireService } from '../../services/annuaire-service';
import { messageErreur } from '../../services/erreur';
import { StatusBadge } from '../../components/status-badge/status-badge';
import { PageTitle } from '../../components/page-title/page-title';

type Onglet = 'stock' | 'reservations';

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
  medicamentChoisi = signal<Medicament | null>(null);
  disponibilites = computed(() =>
    this.stocks().filter((s) => s.medicament.id === this.medicamentChoisi()?.id && s.quantite > 0),
  );
  quantite = 1;

  // ----- Gestion (pharmacien) -----
  onglet = signal<Onglet>('stock');
  pharmacieFiltre = signal<number | null>(null);
  stocksFiltres = computed(() =>
    this.stocks().filter((s) => !this.pharmacieFiltre() || s.pharmacie.id === this.pharmacieFiltre()),
  );
  alertes = computed(() => this.stocks().filter((s) => s.quantite <= s.seuilAlerte).length);
  aPreparer = computed(() => this.reservations().filter((r) => r.statut === 'EN_ATTENTE').length);

  ngOnInit(): void {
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
    this.chargerReservations();
  }

  choisirMedicament(m: Medicament): void {
    this.medicamentChoisi.set(this.medicamentChoisi()?.id === m.id ? null : m);
    this.quantite = 1;
  }

  reserver(stock: Stock): void {
    this.message.set('');
    this.medicamentService.reserver(stock.id, this.auth.patientId(), this.quantite || 1).subscribe({
      next: () => {
        this.message.set(`Votre réservation de ${stock.medicament.nom} à ${stock.pharmacie.nom} est enregistrée.`);
        this.medicamentChoisi.set(null);
        this.chargerStocks();
        this.chargerReservations();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  changerStatut(reservation: Reservation, statut: StatutReservation): void {
    this.medicamentService.changerStatut(reservation.id, statut).subscribe({
      next: () => this.chargerReservations(),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  private chargerStocks(): void {
    const requetes = this.pharmacies().map((p) => this.medicamentService.getStocksPharmacie(p.id));
    if (requetes.length === 0) return;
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
