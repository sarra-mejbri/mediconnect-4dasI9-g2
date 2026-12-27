"""Historique synthetique realiste pour la demonstration (prevu par le dossier technique).

Structure connue, que les modeles doivent retrouver :
- demande : effet du jour de la semaine (lundi fort, dimanche faible), tendance legere,
  popularite par medicament et taille par pharmacie, bruit de Poisson ;
- admissions / sorties : moins de sorties le week-end ;
- prises : oubli plus frequent a 20h et le week-end, et selon le patient.
"""
import uuid
from datetime import datetime, timedelta

import numpy as np

EFFET_JOUR = [1.35, 1.15, 1.05, 1.0, 1.1, 0.75, 0.55]      # lundi ... dimanche
POPULARITE = {1: 3.0, 2: 1.6, 3: 2.2, 4: 1.0, 5: 0.6, 6: 1.3}  # medicaments 1..6 (MS1)
TAILLE = {1: 1.0, 2: 0.7, 3: 1.3}                             # pharmacies 1..3
STOCKS = {(1, 1): 24, (1, 3): 26, (2, 1): 40, (2, 2): 3, (3, 4): 12, (3, 6): 30}


def generer(jours: int = 90) -> list[tuple[str, dict]]:
    rng = np.random.default_rng(42)
    maintenant = datetime.now().replace(hour=12, minute=0, second=0, microsecond=0)
    debut = maintenant - timedelta(days=jours)
    evts = []

    def ajouter(type_evt, date, **contenu):
        evts.append((type_evt, {"eventId": str(uuid.uuid4()),
                                "date": date.isoformat(timespec="seconds"), **contenu}))

    # Lits deja occupes au debut de l'historique
    for _ in range(38):
        ajouter("AdmissionCreee", debut - timedelta(days=1), admissionId=0, patientId="P000", type="PROGRAMMEE")

    for j in range(jours):
        jour = debut + timedelta(days=j)
        dow = jour.weekday()
        tendance = 1 + 0.004 * j
        for pharmacie, taille in TAILLE.items():
            for medicament, pop in POPULARITE.items():
                lam = pop * taille * EFFET_JOUR[dow] * tendance
                for _ in range(rng.poisson(lam)):
                    ajouter("ReservationCreee", jour, pharmacieId=pharmacie, medicamentId=medicament, quantite=1)
        for _ in range(rng.poisson(6.0 * (0.6 if dow >= 5 else 1.1))):
            ajouter("AdmissionCreee", jour, admissionId=int(rng.integers(1, 10_000)), patientId="P001",
                    type=str(rng.choice(["PROGRAMMEE", "URGENCE"])))
        for _ in range(rng.poisson(6.0 * (0.6 if dow >= 5 else 1.08))):
            ajouter("SortieEnregistree", jour, admissionId=int(rng.integers(1, 10_000)), patientId="P001",
                    type="DOMICILE")

    # Prises de 20 patients sur 60 jours (3 prises par jour)
    propension = {f"P{i:03d}": rng.uniform(-2.8, -0.8) for i in range(1, 21)}
    for patient, base in propension.items():
        for j in range(60):
            jour = maintenant - timedelta(days=60 - j)
            for heure in (8, 14, 20):
                logit = base + (0.9 if heure == 20 else 0.0) + (0.6 if jour.weekday() >= 5 else 0.0)
                oubli = rng.random() < 1 / (1 + np.exp(-logit))
                prevue = jour.replace(hour=heure)
                ajouter("PriseOubliee" if oubli else "PriseConfirmee", prevue, priseId=0, patientId=patient,
                        medicamentId=int(rng.integers(1, 7)), datePrevue=prevue.isoformat(timespec="seconds"))

    for (pharmacie, medicament), quantite in STOCKS.items():
        ajouter("StockFaible", maintenant, pharmacieId=pharmacie, medicamentId=medicament,
                quantite=quantite, seuilAlerte=15)
    return evts
