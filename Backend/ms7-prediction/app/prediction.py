"""Previsions et recommandations de MS7 (utilisees par les endpoints).

- Demande de medicaments : meilleur modele choisi par backtest, sur 7 jours.
- Risque de rupture : P(demande sur 7 jours > stock), demande ~ loi de Poisson.
- Reapprovisionnement : quantile a 95 % de la demande - stock (niveau de service).
- Chambres : prevision des admissions et des sorties -> occupation.
- Observance : regression logistique (probabilite d'oubli d'une prise).
"""
import threading
from datetime import datetime

import pandas as pd
from scipy.stats import poisson

from app import config, database
from app.ml import observance, series

_verrou = threading.Lock()
_etat = {"demande": series.Resultat(), "admissions": series.Resultat(),
         "sorties": series.Resultat(), "observance": observance.Resultat(),
         "stocks": {}, "occupation": 0, "entraineLe": None}


# ------------------------------------------------------------------ entrainement
def _df_demande(evts):
    lignes = [{"date": pd.Timestamp(e["date"]).normalize(),
               "serie": (int(e["payload"].get("pharmacieId")), int(e["payload"].get("medicamentId"))),
               "y": int(e["payload"].get("quantite", 1))}
              for e in evts if e["payload"].get("pharmacieId") is not None
              and e["payload"].get("medicamentId") is not None]
    return pd.DataFrame(lignes, columns=["date", "serie", "y"])


def _df_flux(evts, nom):
    lignes = [{"date": pd.Timestamp(e["date"]).normalize(), "serie": nom, "y": 1} for e in evts]
    return pd.DataFrame(lignes, columns=["date", "serie", "y"])


def entrainer() -> dict:
    """(Re)entraine tous les modeles a partir des evenements stockes dans MongoDB."""
    reservations = database.lister("ReservationCreee")
    stocks_evts = sorted(database.lister("StockFaible"), key=lambda e: e["date"])
    admissions = database.lister("AdmissionCreee")
    sorties = database.lister("SortieEnregistree")
    prises = database.lister("PriseConfirmee", "PriseOubliee")

    h, t = config.HORIZON_JOURS, config.JOURS_TEST
    nouvel_etat = {
        "demande": series.selectionner(_df_demande(reservations), t, h),
        "admissions": series.selectionner(_df_flux(admissions, "admissions"), t, h),
        "sorties": series.selectionner(_df_flux(sorties, "sorties"), t, h),
        "observance": observance.entrainer(prises),
        "stocks": {(int(e["payload"]["pharmacieId"]), int(e["payload"]["medicamentId"])): int(e["payload"]["quantite"])
                   for e in stocks_evts if e["payload"].get("quantite") is not None},
        "occupation": max(0, len(admissions) - len(sorties)),
        "entraineLe": datetime.now().isoformat(timespec="seconds"),
    }
    with _verrou:
        _etat.update(nouvel_etat)
    return metriques()


def metriques() -> dict:
    with _verrou:
        return {
            "entraineLe": _etat["entraineLe"],
            "demandeMedicaments": {"modeleChoisi": _etat["demande"].choisi, "critere": "MAE (unites/jour), backtest 2 x 7 jours",
                                   "candidats": _etat["demande"].scores},
            "admissions": {"modeleChoisi": _etat["admissions"].choisi, "candidats": _etat["admissions"].scores},
            "sorties": {"modeleChoisi": _etat["sorties"].choisi, "candidats": _etat["sorties"].scores},
            "observance": {"modeleChoisi": _etat["observance"].choisi, "critere": "AUC sur les 20 % de prises les plus recentes",
                           "candidats": _etat["observance"].scores},
        }


# ------------------------------------------------------------------ demande et rupture
def _niveau(probabilite):
    if probabilite is None:
        return "INCONNU"
    return "ELEVE" if probabilite >= 0.5 else "MOYEN" if probabilite >= 0.2 else "FAIBLE"


def prevision_medicaments(pharmacie_id=None, medicament_id=None) -> list[dict]:
    with _verrou:
        res, stocks = _etat["demande"], dict(_etat["stocks"])
    previsions = series.prevoir(res, config.HORIZON_JOURS)
    resultats = []
    for (pharmacie, medicament), valeurs in previsions.items():
        if pharmacie_id is not None and pharmacie != pharmacie_id:
            continue
        if medicament_id is not None and medicament != medicament_id:
            continue
        mu = float(valeurs.sum())
        stock = stocks.get((pharmacie, medicament))
        proba = None if stock is None else float(1 - poisson.cdf(stock, mu))   # P(demande > stock)
        resultats.append({
            "pharmacieId": pharmacie, "medicamentId": medicament,
            "demandePrevue": round(mu, 1), "horizonJours": config.HORIZON_JOURS,
            "intervalle90": [int(poisson.ppf(0.05, mu)), int(poisson.ppf(0.95, mu))],
            "demandeParJour": [round(float(v), 2) for v in valeurs],
            "stockConnu": stock,
            "probabiliteRupture": None if proba is None else round(proba, 3),
            "risqueRupture": _niveau(proba),
            "modele": res.choisi,
        })
    return sorted(resultats, key=lambda r: (r["probabiliteRupture"] is None, -(r["probabiliteRupture"] or 0)))


def recommandation_pharmacies(medicament_id: int) -> list[dict]:
    """Pharmacies ou le medicament a le plus faible risque de rupture (stock connu)."""
    candidates = [r for r in prevision_medicaments(medicament_id=medicament_id)
                  if r["probabiliteRupture"] is not None and r["probabiliteRupture"] < 0.5]
    return sorted(candidates, key=lambda r: r["probabiliteRupture"])


def recommandation_reapprovisionnement(pharmacie_id: int) -> list[dict]:
    """Quantite a commander pour couvrir 95 % des scenarios de demande sur 7 jours."""
    resultats = []
    for r in prevision_medicaments(pharmacie_id=pharmacie_id):
        if r["stockConnu"] is None:
            continue
        besoin = int(poisson.ppf(config.NIVEAU_SERVICE, r["demandePrevue"]))
        quantite = besoin - r["stockConnu"]
        if quantite > 0:
            resultats.append({"medicamentId": r["medicamentId"], "stockActuel": r["stockConnu"],
                              "demandePrevue": r["demandePrevue"], "besoinNiveauService95": besoin,
                              "quantiteACommander": quantite, "probabiliteRupture": r["probabiliteRupture"]})
    return sorted(resultats, key=lambda r: -r["quantiteACommander"])


# ------------------------------------------------------------------ chambres
def prevision_chambres(jours: int) -> dict:
    with _verrou:
        adm, sor, occupation = _etat["admissions"], _etat["sorties"], _etat["occupation"]
    entrees = series.prevoir(adm, jours).get("admissions")
    sorties = series.prevoir(sor, jours).get("sorties")
    if entrees is None or sorties is None:
        return {"occupationActuelle": occupation, "capacite": config.CAPACITE_LITS, "jours": []}
    debut = adm.historique["date"].max()
    liste, niveau = [], float(occupation)
    for i in range(jours):
        niveau = max(0.0, niveau + entrees[i] - sorties[i])
        liste.append({"date": str((debut + pd.Timedelta(days=i + 1)).date()),
                      "admissionsPrevues": round(float(entrees[i]), 1), "sortiesPrevues": round(float(sorties[i]), 1),
                      "occupationPrevue": round(niveau), "tauxOccupation": round(niveau / config.CAPACITE_LITS * 100)})
    return {"occupationActuelle": occupation, "capacite": config.CAPACITE_LITS,
            "modeles": {"admissions": adm.choisi, "sorties": sor.choisi}, "jours": liste}


# ------------------------------------------------------------------ observance
def observance_patient(patient_id: str) -> dict:
    with _verrou:
        res = _etat["observance"]
    prises = [e for e in database.lister("PriseConfirmee", "PriseOubliee")
              if str(e["payload"].get("patientId")) == patient_id]
    confirmees = sum(e["type"] == "PriseConfirmee" for e in prises)
    oubliees = len(prises) - confirmees
    demain = (datetime.now().weekday() + 1) % 7
    risques = observance.risque_par_heure(res, patient_id, demain)
    heure_risque = max(risques, key=risques.get)
    if not prises:
        conseil = "Pas encore de prise enregistree pour ce patient."
    elif risques[heure_risque] >= 0.3:
        conseil = f"Risque d'oubli eleve a {heure_risque}h : programmer un rappel supplementaire a cette heure."
    else:
        conseil = "Risque d'oubli faible : rappels habituels suffisants."
    return {"patientId": patient_id, "prisesConfirmees": confirmees, "prisesOubliees": oubliees,
            "tauxObservance": round(confirmees / len(prises) * 100) if prises else None,
            "risqueOubliDemainParHeure": {f"{h}h": round(p, 3) for h, p in risques.items()},
            "recommandation": conseil, "modele": res.choisi or "aucun (pas assez de prises)"}
