import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Garde, ServiceUrgence, Zone } from '../../models/garde';
import { Pharmacie } from '../../models/medicament';
import { GardeService } from '../../services/garde-service';
import { MedicamentService } from '../../services/medicament-service';
import { aujourdhui, messageErreur } from '../../services/erreur';
import { PageTitle } from '../../components/page-title/page-title';

@Component({
  selector: 'app-gardes',
  imports: [DatePipe, DecimalPipe, FormsModule, PageTitle],
  templateUrl: './gardes.html',
  styleUrl: './gardes.css',
})
export class Gardes implements OnInit {
  private gardeService = inject(GardeService);
  private medicamentService = inject(MedicamentService);

  erreur = signal('');
  zones = signal<Zone[]>([]);
  gardes = signal<Garde[]>([]);
  pharmacies = signal<Pharmacie[]>([]);

  // Filtre des gardes (zone + date)
  zoneFiltre = signal('');
  dateFiltre = signal('');
  // Gardes a venir (ou toutes si aucune n'est a venir), triees par date
  gardesFiltrees = computed(() => {
    const triees = [...this.gardes()]
      .filter((g) => !this.zoneFiltre() || g.zone === this.zoneFiltre())
      .filter((g) => !this.dateFiltre() || g.date === this.dateFiltre())
      .sort((a, b) => (a.date + a.heureDebut).localeCompare(b.date + b.heureDebut));
    const aVenir = triees.filter((g) => g.date >= aujourdhui());
    return aVenir.length > 0 ? aVenir : triees;
  });

  // Urgences les plus proches d'une zone
  zoneUrgence = signal<Zone | null>(null);
  rayonKm = signal(50);
  urgences = signal<ServiceUrgence[]>([]);
  rechercheFaite = signal(false);

  ngOnInit(): void {
    this.gardeService.getZones().subscribe({
      next: (liste) => this.zones.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    this.gardeService.getGardes().subscribe({
      next: (liste) => this.gardes.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    // Nom des pharmacies : donnees de MS1 (MS5 ne stocke que pharmacieId)
    this.medicamentService.getPharmacies().subscribe({
      next: (liste) => this.pharmacies.set(liste),
      error: () => this.pharmacies.set([]),
    });
  }

  nomPharmacie(id: number): string {
    return this.pharmacies().find((p) => p.id === id)?.nom ?? `Pharmacie #${id}`;
  }

  choisirZoneUrgence(zone: Zone): void {
    this.zoneUrgence.set(zone);
    this.chercherUrgences();
  }

  libelleType(type: string): string {
    const libelles: Record<string, string> = {
      HOPITAL: 'Hôpital',
      CLINIQUE: 'Clinique',
      SAMU: 'SAMU',
      PROTECTION_CIVILE: 'Protection civile',
    };
    return libelles[type] ?? type;
  }

  chercherUrgences(): void {
    const zone = this.zoneUrgence();
    if (!zone) return;
    this.gardeService.getUrgencesProches(zone.latitude, zone.longitude, this.rayonKm()).subscribe({
      next: (liste) => {
        this.urgences.set(liste);
        this.rechercheFaite.set(true);
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
