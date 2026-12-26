"""Prevision de series de comptages journaliers (demande, admissions, sorties).

Plusieurs modeles candidats sont evalues par backtest (MAE sur les dernieres semaines) ;
le meilleur est choisi automatiquement puis reentraine sur tout l'historique.
"""
from dataclasses import dataclass, field

import numpy as np
import pandas as pd
from sklearn.ensemble import HistGradientBoostingRegressor
from sklearn.linear_model import PoissonRegressor

VARIABLES = ["jour_semaine", "lag1", "lag7", "moy7", "moy28", "tendance", "serie_code"]


def completer(df: pd.DataFrame) -> pd.DataFrame:
    """df(date, serie, y) -> une ligne par (serie, jour), jours sans evenement = 0."""
    if df.empty:
        return df
    jours = pd.date_range(df["date"].min(), df["date"].max(), freq="D")
    index = pd.MultiIndex.from_product([sorted(df["serie"].unique()), jours], names=["serie", "date"])
    return (df.groupby(["serie", "date"])["y"].sum().reindex(index, fill_value=0)
            .reset_index().sort_values(["serie", "date"]).reset_index(drop=True))


def _variables(df: pd.DataFrame, codes: dict, debut: pd.Timestamp) -> pd.DataFrame:
    g = df.groupby("serie")["y"]
    x = pd.DataFrame(index=df.index)
    x["jour_semaine"] = df["date"].dt.dayofweek
    x["lag1"] = g.shift(1)
    x["lag7"] = g.shift(7)
    x["moy7"] = g.transform(lambda s: s.shift(1).rolling(7, min_periods=1).mean())
    x["moy28"] = g.transform(lambda s: s.shift(1).rolling(28, min_periods=1).mean())
    x["tendance"] = (df["date"] - debut).dt.days
    x["serie_code"] = df["serie"].map(codes)
    return x


# ------------------------------------------------------------------ modeles candidats
class _Baseline:
    """Moyenne des 28 derniers jours (la methode de depart)."""
    nom = "Moyenne mobile 28 jours (baseline)"

    def entrainer(self, df):
        return self

    def prevoir(self, historique, horizon):
        moy = historique.groupby("serie")["y"].apply(lambda s: s.tail(28).mean())
        return {serie: np.full(horizon, m) for serie, m in moy.items()}


class _SaisonnierNaif:
    """Meme jour de la semaine precedente."""
    nom = "Naif saisonnier (J-7)"

    def entrainer(self, df):
        return self

    def prevoir(self, historique, horizon):
        res = {}
        for serie, s in historique.groupby("serie")["y"]:
            derniere_semaine = s.tail(7).to_numpy()
            if len(derniere_semaine) < 7:
                derniere_semaine = np.full(7, s.mean())
            res[serie] = np.resize(derniere_semaine, horizon).astype(float)
        return res


class _ModeleVariables:
    """Modele supervise sur les variables (jour de semaine, retards, moyennes...), prevision recursive."""

    def __init__(self, nom, fabrique):
        self.nom = nom
        self.fabrique = fabrique

    def entrainer(self, df):
        self.debut = df["date"].min()
        self.codes = {s: i for i, s in enumerate(sorted(df["serie"].unique()))}
        x = _variables(df, self.codes, self.debut)
        masque = x["lag7"].notna()
        self.modele = self.fabrique().fit(x[masque][VARIABLES].fillna(0), df[masque]["y"])
        return self

    def prevoir(self, historique, horizon):
        travail = historique[["serie", "date", "y"]].copy()
        dernier_jour = travail["date"].max()
        for h in range(1, horizon + 1):
            jour = dernier_jour + pd.Timedelta(days=h)
            nouvelles = pd.DataFrame({"serie": sorted(travail["serie"].unique()), "date": jour, "y": np.nan})
            travail = pd.concat([travail, nouvelles], ignore_index=True).sort_values(["serie", "date"])
            travail = travail.reset_index(drop=True)
            x = _variables(travail.assign(y=travail["y"].astype(float)), self.codes, self.debut)
            lignes = travail["date"] == jour
            pred = np.clip(self.modele.predict(x[lignes][VARIABLES].fillna(0)), 0, None)
            travail.loc[lignes, "y"] = pred
        futur = travail[travail["date"] > dernier_jour]
        return {serie: s["y"].to_numpy(dtype=float) for serie, s in futur.groupby("serie")}


def candidats():
    return [
        _Baseline(),
        _SaisonnierNaif(),
        _ModeleVariables("Regression de Poisson (GLM)",
                         lambda: PoissonRegressor(alpha=1e-3, max_iter=1000)),
        _ModeleVariables("Gradient Boosting (loss Poisson)",
                         lambda: HistGradientBoostingRegressor(loss="poisson", max_iter=200,
                                                               learning_rate=0.05,
                                                               categorical_features=[0, 6],
                                                               random_state=42)),
    ]


# ------------------------------------------------------------------ selection
@dataclass
class Resultat:
    modele: object = None
    historique: pd.DataFrame = field(default_factory=pd.DataFrame)
    scores: list = field(default_factory=list)   # [{"modele", "mae"}]
    choisi: str = ""


def _mae(modele, df, jours_test, horizon):
    """Backtest : fenetres de `horizon` jours sur les `jours_test` derniers jours."""
    fin = df["date"].max()
    erreurs = []
    for k in range(jours_test // horizon, 0, -1):
        coupure = fin - pd.Timedelta(days=k * horizon)
        train = df[df["date"] <= coupure]
        test = df[(df["date"] > coupure) & (df["date"] <= coupure + pd.Timedelta(days=horizon))]
        prevision = modele.entrainer(train).prevoir(train, horizon)
        for serie, s in test.groupby("serie"):
            reel = s["y"].to_numpy(dtype=float)
            erreurs.extend(np.abs(prevision[serie][:len(reel)] - reel))
    return float(np.mean(erreurs))


def selectionner(df: pd.DataFrame, jours_test: int, horizon: int) -> Resultat:
    """Evalue chaque candidat, garde le meilleur (MAE la plus faible) et le reentraine sur tout."""
    df = completer(df)
    resultat = Resultat(historique=df)
    if df.empty:
        return resultat
    nb_jours = df["date"].nunique()
    liste = candidats()
    if nb_jours >= jours_test + 35:      # assez d'historique pour un backtest fiable
        for m in liste:
            resultat.scores.append({"modele": m.nom, "mae": round(_mae(m, df, jours_test, horizon), 3)})
        meilleur = min(resultat.scores, key=lambda s: s["mae"])["modele"]
    else:                                # trop peu de donnees : baseline
        meilleur = liste[0].nom
    resultat.modele = next(m for m in liste if m.nom == meilleur).entrainer(df)
    resultat.choisi = meilleur
    return resultat


def prevoir(resultat: Resultat, horizon: int) -> dict:
    if resultat.modele is None:
        return {}
    return resultat.modele.prevoir(resultat.historique, horizon)
