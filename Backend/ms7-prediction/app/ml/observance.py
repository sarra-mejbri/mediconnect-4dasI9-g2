"""Observance : probabilite qu'un patient oublie une prise (regression logistique).

Variables : heure de la prise, jour de la semaine, week-end, taux d'oubli passe du patient.
Evaluation : AUC sur les 20 % de prises les plus recentes, comparee a la baseline
"taux d'oubli passe du patient".
"""
from dataclasses import dataclass, field

import numpy as np
import pandas as pd
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import roc_auc_score
from sklearn.preprocessing import OneHotEncoder

HEURES = [8, 14, 20]


@dataclass
class Resultat:
    modele: object = None
    encodeur: object = None
    taux_patient: dict = field(default_factory=dict)
    taux_global: float = 0.0
    scores: list = field(default_factory=list)
    choisi: str = ""


def construire(evenements: list[dict]) -> pd.DataFrame:
    lignes = []
    for e in evenements:
        p = e["payload"]
        prevue = pd.to_datetime(p.get("datePrevue"), errors="coerce")
        if pd.isna(prevue):
            continue
        lignes.append({"patient": str(p.get("patientId")), "datePrevue": prevue,
                       "oubli": 1 if e["type"] == "PriseOubliee" else 0})
    df = pd.DataFrame(lignes)
    if df.empty:
        return df
    df = df.sort_values("datePrevue").reset_index(drop=True)
    df["heure"] = df["datePrevue"].dt.hour
    df["jour_semaine"] = df["datePrevue"].dt.dayofweek
    df["weekend"] = (df["jour_semaine"] >= 5).astype(int)
    # taux d'oubli du patient AVANT cette prise (pas de fuite d'information)
    g = df.groupby("patient")["oubli"]
    df["taux_passe"] = (g.cumsum() - df["oubli"]) / g.cumcount().replace(0, np.nan)
    df["taux_passe"] = df["taux_passe"].fillna(df["oubli"].mean())
    return df


def _matrice(df, encodeur):
    cat = encodeur.transform(df[["heure", "jour_semaine"]])
    return np.hstack([cat, df[["weekend", "taux_passe"]].to_numpy()])


def entrainer(evenements: list[dict]) -> Resultat:
    df = construire(evenements)
    res = Resultat()
    if df.empty:
        return res
    res.taux_global = float(df["oubli"].mean())
    res.taux_patient = df.groupby("patient")["oubli"].mean().to_dict()
    if len(df) < 200 or df["oubli"].nunique() < 2:
        res.choisi = "Taux d'oubli passe du patient (baseline)"
        return res

    coupure = int(len(df) * 0.8)
    train, test = df.iloc[:coupure], df.iloc[coupure:]
    encodeur = OneHotEncoder(handle_unknown="ignore", sparse_output=False).fit(train[["heure", "jour_semaine"]])
    modele = LogisticRegression(max_iter=1000).fit(_matrice(train, encodeur), train["oubli"])
    if test["oubli"].nunique() == 2:
        auc_modele = roc_auc_score(test["oubli"], modele.predict_proba(_matrice(test, encodeur))[:, 1])
        auc_base = roc_auc_score(test["oubli"], test["taux_passe"])
        res.scores = [{"modele": "Taux d'oubli passe du patient (baseline)", "auc": round(auc_base, 3)},
                      {"modele": "Regression logistique", "auc": round(auc_modele, 3)}]
    # reentrainement sur toutes les prises
    res.encodeur = OneHotEncoder(handle_unknown="ignore", sparse_output=False).fit(df[["heure", "jour_semaine"]])
    res.modele = LogisticRegression(max_iter=1000).fit(_matrice(df, res.encodeur), df["oubli"])
    res.choisi = "Regression logistique"
    return res


def risque_par_heure(res: Resultat, patient_id: str, jour_semaine: int) -> dict:
    """Probabilite d'oubli pour chaque heure de prise habituelle."""
    taux = res.taux_patient.get(patient_id, res.taux_global)
    if res.modele is None:
        return {h: taux for h in HEURES}
    x = pd.DataFrame({"heure": HEURES, "jour_semaine": jour_semaine,
                      "weekend": int(jour_semaine >= 5), "taux_passe": taux})
    proba = res.modele.predict_proba(_matrice(x, res.encodeur))[:, 1]
    return {h: float(p) for h, p in zip(HEURES, proba)}
