# MS7 - Prediction et recommandation (Python / FastAPI)

Service commun de MediConnect. Il **ecoute les evenements** des autres services (RabbitMQ),
les **stocke dans MongoDB** et en tire des **previsions a 7 jours** et des **recommandations**.
Pour chaque besoin, **plusieurs modeles sont compares par backtest et le meilleur est retenu**.

## Lancer en local

Prerequis : Eureka (8761), RabbitMQ (5672), MongoDB (27017) et Keycloak (8180) demarres.

```bash
# MongoDB avec Docker (une seule fois)
docker run -d --name mongo-ms7 -p 27017:27017 mongo:7

cd Backend/ms7-prediction
python -m venv venv
venv\Scripts\activate          # Windows (Linux/Mac : source venv/bin/activate)
pip install -r requirements.txt
uvicorn app.main:app --port 8087
```

Swagger : http://localhost:8087/docs (ou via la Gateway : http://localhost:8080/swagger-ui.html) - Eureka affiche **MS7-PREDICTION**.
Pour la demonstration : `POST /api/demo/seed` avec un jeton **admin1** (90 jours d'historique synthetique), puis les endpoints ci-dessous.

## Securite

Comme les services Spring, MS7 est un *resource server* :
- le jeton Keycloak est verifie dans MS7 (signature avec les cles JWKS du realm, expiration, emetteur) : `app/securite.py` ;
- les roles sont lus dans `resource_access.mediconnect-gateway.roles` et controles par endpoint (equivalent de `@PreAuthorize`) ;
- 401 sans jeton ou jeton invalide, 403 si le role ne convient pas, 503 si Keycloak est injoignable ;
- toutes les erreurs sont au format **Problem Details** (`application/problem+json`) : `app/erreurs.py`.

Variables : `KEYCLOAK_JWK_URI` (cles publiques) et `KEYCLOAK_ISSUER_URI` (emetteur attendu, `http://localhost:8180/realms/mediconnect`).

## Endpoints

| Methode | Endpoint | Description | Roles |
|---|---|---|---|
| GET | `/api/forecast/medications?pharmacieId=&medicamentId=` | Demande prevue sur 7 jours, intervalle a 90 %, probabilite de rupture (aussi appele par MS1) | tous |
| GET | `/api/forecast/rooms?jours=7` | Admissions, sorties et occupation prevues des chambres | MEDECIN, PHARMACIEN, ADMIN |
| GET | `/api/recommendations/pharmacies?medicamentId=` | Pharmacies ou le medicament a le plus faible risque de rupture | tous |
| GET | `/api/recommendations/restock?pharmacieId=` | Quantites a commander (niveau de service 95 %) | MEDECIN, PHARMACIEN, ADMIN |
| GET | `/api/forecast/adherence?patientId=` | Observance et risque d'oubli par heure de prise (evenements de MS4) | PATIENT (lui-meme), MEDECIN, PHARMACIEN, ADMIN |
| GET | `/api/models/metrics` | Scores des modeles candidats et modele retenu | MEDECIN, PHARMACIEN, ADMIN |
| POST | `/api/models/retrain` | Reentrainement sur les evenements stockes | ADMIN |
| POST | `/api/demo/seed?jours=90` | Historique synthetique realiste + reentrainement | ADMIN |

## Modeles

### Demande de medicaments, admissions, sorties (series de comptages journaliers)
Une serie par (pharmacie, medicament). Candidats compares :

| Modele | Idee |
|---|---|
| Moyenne mobile 28 jours | baseline |
| Naif saisonnier | meme jour de la semaine precedente |
| Regression de Poisson (GLM) | variables : jour de semaine, demande J-1 et J-7, moyennes 7 et 28 jours, tendance, serie |
| Gradient Boosting (loss Poisson) | memes variables, non lineaire, un modele global pour toutes les series |

**Selection** : backtest sur les 14 derniers jours (2 fenetres de 7 jours, prevision recursive),
critere **MAE** ; le meilleur est reentraine sur tout l'historique. S'il y a moins de 49 jours d'historique,
la baseline est utilisee.

### Risque de rupture et reapprovisionnement
- La demande sur 7 jours est modelisee par une **loi de Poisson** de moyenne = prevision.
- **Probabilite de rupture** = P(demande > stock) ; niveau ELEVE >= 50 %, MOYEN >= 20 %, sinon FAIBLE.
- **Quantite a commander** = quantile 95 % de la demande - stock (logique du *newsvendor*).
- Le stock est connu par les evenements `StockFaible` de MS1.

### Chambres
Occupation prevue = occupation actuelle + admissions prevues - sorties prevues (jour par jour).

### Observance
**Regression logistique** : probabilite d'oubli d'une prise selon l'heure, le jour de la semaine,
le week-end et le taux d'oubli passe du patient (calcule sans fuite d'information).
Evaluation : **AUC** sur les 20 % de prises les plus recentes, comparee a la baseline
« taux d'oubli passe du patient ».

### Donnees de demonstration
`app/synthetic.py` genere 90 jours d'evenements avec une structure connue (effet du jour de la semaine,
tendance, popularite des medicaments, oubli plus frequent a 20 h et le week-end). On verifie que les
modeles retrouvent cette structure et battent la baseline.

## Evenements ecoutes (queues durables)

`reservationCreee.ms7`, `stockFaible.ms7`, `resultatDisponible.ms7`, `rendezVousReserve.ms7`,
`rendezVousAnnule.ms7`, `priseConfirmee.ms7`, `priseOubliee.ms7`, `admissionCreee.ms7`, `sortieEnregistree.ms7`, `gardePlanifiee.ms7`

Chaque message est enregistre tel quel (collection `evenements_recus`) ; un `eventId` deja recu est ignore.

## Organisation du code

| Fichier | Role |
|---|---|
| `app/main.py` | API FastAPI, enregistrement Eureka, demarrage du consommateur et entrainement |
| `app/consumer.py` | Ecoute RabbitMQ (une queue par evenement) |
| `app/database.py` | MongoDB (evenements recus) |
| `app/prediction.py` | Previsions, probabilites de rupture, recommandations |
| `app/ml/series.py` | Modeles de series de comptages + selection par backtest |
| `app/ml/observance.py` | Regression logistique d'observance |
| `app/synthetic.py` | Historique synthetique realiste |
| `app/config.py` | Configuration (variables d'environnement pour Docker) |
