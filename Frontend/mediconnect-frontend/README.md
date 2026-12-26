# MediConnect — Frontend Angular

Angular 21 (composants standalone, signals) + Bootstrap 5. Toutes les requêtes passent par l'API Gateway, sécurisée par Keycloak.

## Lancer en développement
Prérequis : le backend tourne (`docker compose up -d` à la racine, ou les services lancés depuis IntelliJ) avec la Gateway sur 8080 et Keycloak sur 8180.

```bash
npm install
ng serve
```
Ouvrir http://localhost:4200 : l'application redirige vers la page de connexion Keycloak (thème MediConnect, `Documentation/keycloak/themes`), puis revient connectée. Le fichier `proxy.conf.json` redirige `/api` vers la Gateway.

Comptes de démonstration (mot de passe = identifiant) : `patient1`, `medecin1`, `pharmacien1`, `laborantin1`, `admin1`.
Convention de démo : `patient1` correspond au patient `P001` et `medecin1` au médecin `M001`.

## Pages
| Page | Microservice | Rôles |
|---|---|---|
| Médicaments, stocks, réservations | MS1 | tous |
| Analyses et résultats | MS2 | tous (saisie : LABORANTIN, ADMIN) |
| Rendez-vous | MS3 | tous |
| Traitements, prescriptions, prises | MS4 | PATIENT, MEDECIN, ADMIN |
| Gardes et urgences | MS5 | tous |
| Hospitalisation | MS6 | tous (gestion : MEDECIN, ADMIN) |
| Prédictions | MS7 | MEDECIN, PHARMACIEN, ADMIN |

Marquer une prise « confirmée » ou « oubliée » (page Traitements) déclenche l'événement RabbitMQ de MS4 vers MS7. L'observance est ensuite visible dans Prédictions.

## Docker
```bash
ng build
docker build -t sarra101/mediconnect-frontend:1.0 .
```
L'image nginx sert le front et redirige `/api` vers `gateway:8080`. La connexion se fait directement sur Keycloak (http://localhost:8180). Dans le `docker-compose.yml` racine, le service s'appelle `frontend` (port 4200).
