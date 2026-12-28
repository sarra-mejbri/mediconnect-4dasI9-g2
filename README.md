# MediConnect — Plateforme de coordination des services médicaux

![CI MediConnect](https://github.com/sarra-mejbri/mediconnect-4dasI9-g2/actions/workflows/ci.yml/badge.svg)

Mini-projet du module **Applications Web Distribuées** · Classe **4DASI9** · Groupe 2 · 2026–2027

## Équipe

| Membre | Microservice | Base |
|---|---|---|
| Bochra Damak | MS1 — Médicaments & pharmacies | MySQL |
| Yassine Gasmi | MS2 — Analyses & laboratoires | PostgreSQL |
| Rawen Aouina | MS3 — Rendez-vous médicaux | MySQL |
| Sarra Mejbri | MS4 — Traitements & rappels | MySQL |
| Bechir Belgaied | MS5 — Gardes & urgences | PostgreSQL |
| Rania Ben Haj Hmida | MS6 — Hospitalisation & séjours | PostgreSQL |
| Toute l'équipe | MS7 — Prédiction & recommandation (Python / FastAPI, service partagé) | MongoDB |

L'équipe porte aussi l'infrastructure : Eureka, Config Server, Gateway, Keycloak, RabbitMQ, Docker Compose et le front-end Angular.

## Architecture

```
Angular (4200) ──► Keycloak (8180) : connexion, jeton JWT
      │
      ▼  Authorization: Bearer <JWT>
API Gateway (8080) ── routes lb:// ──► MS1 … MS7
      │                                 │  OpenFeign (synchrone, par nom Eureka)
Eureka (8761)   Config Server (8888)    │  RabbitMQ (asynchrone, événements)
                                        ▼
                     une base dédiée par microservice
```

- **Gateway** : point d'entrée unique, vérifie le jeton, route vers les services avec `lb://` (Eureka).
- **Keycloak** : realm `mediconnect`, client `mediconnect-gateway` (rôles) et `mediconnect-frontend` (PKCE).
- **Chaque microservice** revérifie le jeton et contrôle les rôles (`@PreAuthorize`).
- **Communication** : contrat complet dans [Documentation/Communication.md](Documentation/Communication.md).
- **Diagrammes** : [Documentation/Diagrams](Documentation/Diagrams).

## Lancer le projet

Prérequis : Docker Desktop, Java 17, Maven, Node.js 22.

```bash
# 1. Construire les jar des microservices Spring
cd Backend
mvn clean package -DskipTests
cd ..

# 2. Construire le front
cd Frontend/mediconnect-frontend
npm install
npx ng build
cd ../..

# 3. Tout démarrer (bases, Keycloak, RabbitMQ, Eureka, Config Server, Gateway, MS1 à MS7, front)
docker compose up -d --build

# Suivre l'état
docker compose ps
docker compose logs -f ms4-traitements

# Arrêter
docker compose down          # garde les données
docker compose down -v       # supprime aussi les bases
```

Le premier démarrage prend quelques minutes : les services attendent le Config Server, puis s'enregistrent dans Eureka. Une erreur « service indisponible » juste après le démarrage est normale ; il suffit d'attendre que tous les services soient **UP** dans Eureka.

## Adresses et ports

| Composant | URL / port |
|---|---|
| Front Angular | http://localhost:4200 |
| API Gateway | http://localhost:8080 |
| Swagger de tous les services (via la Gateway) | http://localhost:8080/swagger-ui.html |
| Eureka | http://localhost:8761 |
| Config Server | http://localhost:8888 |
| Keycloak (console admin : `admin` / `admin`) | http://localhost:8180 |
| RabbitMQ (`guest` / `guest`) | http://localhost:15673 |
| MS1 Médicaments | 8085 |
| MS2 Analyses | 8082 |
| MS3 Rendez-vous | 8083 |
| MS4 Traitements | 8084 |
| MS5 Gardes | 8081 |
| MS6 Hospitalisation | 8086 |
| MS7 Prédiction | 8087 |
| MySQL / PostgreSQL / MongoDB (depuis le PC) | 3307 / 5433 / 27018 |
| Redis, cache de MS1 (depuis le PC) | 6380 |

Les ports des microservices sont ouverts pour le débogage ; en fonctionnement normal, **tous les appels passent par la Gateway (8080)**.

## Comptes de test (realm `mediconnect`)

Mot de passe = nom d'utilisateur.

| Utilisateur | Rôle | Code utilisé dans les services |
|---|---|---|
| `patient1` | PATIENT | `P001` |
| `medecin1` | MEDECIN | `M001` |
| `pharmacien1` | PHARMACIEN | — |
| `laborantin1` | LABORANTIN | — |
| `admin1` | ADMIN | — |

Convention : `patientN` → `PNNN`, `medecinN` → `MNNN`.

Le realm est importé automatiquement au démarrage depuis [Documentation/keycloak/mediconnect-realm.json](Documentation/keycloak/mediconnect-realm.json), avec le thème de connexion MediConnect.

## Tester les API

- **Postman** : importer [Documentation/MediConnect.postman_collection.json](Documentation/MediConnect.postman_collection.json). La requête « 0. Obtenir un token » remplit automatiquement la variable `token` ; le dossier « Sécurité » montre le **401** (sans jeton) et le **403** (mauvais rôle).
- **Swagger** : http://localhost:8080/swagger-ui.html, choisir le service en haut à droite, bouton **Authorize** pour coller le jeton.
- Les erreurs sont renvoyées au format **Problem Details** (`application/problem+json`).

## Intégration et déploiement continus (CI/CD)

Le workflow [.github/workflows/ci.yml](.github/workflows/ci.yml) (GitHub Actions) :

| Étape | Quand | Ce qu'elle fait |
|---|---|---|
| **CI** MS4 | chaque push et pull request | compilation, 11 tests (JUnit, H2, MockMvc), rapport des tests, construction de l'image Docker |
| **CI** Front | chaque push et pull request | `npm ci` puis `ng build` |
| **CI** Compose | chaque push et pull request | vérification du `docker-compose.yml` |
| **CD** MS4 | push sur `main`, si toute la CI est verte | publication de l'image `sarra101/mediconnect-ms4-traitements` sur Docker Hub (tags `latest` et `sha-<commit>`) |

La règle de protection de `main` exige que la CI soit verte avant de fusionner une pull request. Les résultats sont dans l'onglet **Actions** ; l'historique des déploiements dans **Environments → production**.

## Organisation Git

- `main` est protégée : fusion uniquement par pull request avec une approbation.
- Une branche par microservice (`ms1-medicaments`, `ms4-traitements`, …).
- Version finale : tag **`v2.0`**.

## Écarts par rapport à la conception (validation 1)

| Conception (validation 1) | Réalisation finale | Justification |
|---|---|---|
| MS5 : MongoDB | PostgreSQL avec JPA pour les zones, gardes, urgences et alertes | Relations entre les zones et les gardes, intégrité des références et transactions |
| MS5 : disponibilité des urgences | Nombre global de chambres libres fourni par MS6, absent si MS6 est indisponible | MS6 ne fournit pas de correspondance entre une chambre et un établissement de MS5 |
| Certains services seulement producteurs ou seulement consommateurs d'événements | **Chaque microservice est à la fois producteur et consommateur** RabbitMQ (11 événements) | Mettre en œuvre toute la communication asynchrone vue en cours dans chaque service |
| Rappels de MS4 limités aux événements reçus | Génération automatique des prises et **tâche planifiée** (`@Scheduled`) : prises oubliées et rappels 30 min avant | Rendre les rappels réellement utiles au patient |
| Seule la Gateway exposée | Ports des services et des bases aussi ouverts sur le PC | Débogage et démonstration ; les appels applicatifs passent toujours par la Gateway |
| — | Erreurs au format Problem Details, DTO + mapper, tests d'intégration (H2, MockMvc) | Qualité des API demandée en validation 2 |
| — | Intégration continue GitHub Actions | Valeur ajoutée |
| MS6 : contrainte d'exclusion PostgreSQL contre deux séjours simultanés dans une chambre | Contrôle dans le service, avec **verrou sur la chambre** pendant l'attribution | Renvoyer une erreur 409 claire à l'utilisateur et pouvoir tester la règle avec H2 |
| MS6 : endpoint dédié `GET /api/admissions/active?patientId=` | Filtres sur la liste : `GET /api/admissions?patientId=&statut=EN_COURS` | Un seul endpoint pour tous les besoins |
| MS6 : `AdmissionCreee` contient le service, `SortieEnregistree` contient la chambre | Les deux événements contiennent `admissionId`, `patientId` et `type` | La chambre, donc le service, n'est attribuée qu'après l'admission |
| MS6 : publie seulement vers MS7 | Publie aussi `AdmissionCreee` vers MS2 et écoute `ResultatDisponible` : un résultat critique crée une **alerte** (entité `AlerteHospitalisation`) que le médecin peut admettre ou ignorer | Signaler vite un patient à risque ; la décision d'hospitaliser reste au médecin |
| MS6 : règles limitées à la chambre occupée et au patient déjà sorti | Un patient ne peut avoir qu'**une seule admission en cours** (409) | Éviter qu'un patient soit hospitalisé deux fois en même temps |
| MS2 : seulement producteur d'événements | Écoute aussi `AdmissionCreee` : une admission en urgence crée un **bilan d'entrée** (demande `URGENTE`, prescripteur `URGENCES`, premier laboratoire) | Préparer les analyses dès l'arrivée du patient ; l'événement ne contient ni médecin ni laboratoire |
| MS2 : `ResultatDisponible` envoyé à MS4 et MS7 | Envoyé aussi à MS3 et MS6 | Résultat critique : rendez-vous prioritaire et alerte d'hospitalisation |
| — | MS2 : **Resilience4j** sur l'appel à MS6 (timeout, retry, circuit breaker, repli en priorité `NORMALE`), état sur http://localhost:8082/actuator/circuitbreakers | Valeur ajoutée |
| MS3 : contrainte d'unicité en base contre deux rendez-vous sur le même créneau | **Verrou** sur le médecin et le créneau pendant la réservation, erreur 409 | Garder l'historique : un créneau libéré par une annulation peut être réservé à nouveau |
| MS3 : entité `Consultation` (compte rendu) | Statut `HONORE` du rendez-vous, accepté seulement après l'heure de fin | Suivre les consultations faites sans gérer de dossier médical |
| MS3 : seulement producteur d'événements | Écoute aussi `ResultatDisponible` : un résultat critique crée une **demande de rendez-vous prioritaire** (`GET /api/appointments/requests`) | Proposer vite un rendez-vous à un patient à risque |
| MS3 : réservation par le patient | Le médecin et l'admin peuvent aussi réserver pour un patient | Rendez-vous de suivi demandé par MS6 à la sortie |
| — | MS6 : supervision **Prometheus + Grafana** (http://localhost:3000) : chambres, patients hospitalisés, alertes, temps de réponse | Valeur ajoutée |
| MS1 : `GET /api/medications?nom=`, `GET /api/medications/{id}`, `POST /api/reservations` (201), `PATCH /api/reservations/{id}` | `/search/{nom}`, `/get/{id}`, `/add/{idStock}` (200), `PUT /changer-statut/{id}/{statut}` | Une URL explicite par action, comme dans les ateliers du cours |
| MS1 : `StockFaible` envoyé seulement à MS7 | Envoyé aussi à MS5 | Signaler les pharmacies de garde qui ont un stock faible |
| MS1 : seulement producteur d'événements | Écoute aussi `PrescriptionCreee` (MS4) : si le stock total du médicament est bas, publie `StockFaible` | Anticiper une rupture dès la prescription |
| MS1 : 409 seulement si le stock est insuffisant | 409 aussi si le patient a déjà une réservation en cours sur le même stock, ou si le changement de statut est impossible | Éviter les doublons et garder un stock exact |
| — | MS1 : cache **Redis** des médicaments et des pharmacies (vidé à chaque modification, 10 minutes maximum) ; si Redis est arrêté, MS1 continue avec MySQL | Valeur ajoutée |

_Chaque membre complète ce tableau avec les écarts propres à son microservice._

## Documentation

| Document | Emplacement |
|---|---|
| Contrat de communication (Feign, RabbitMQ) | `Documentation/Communication.md` |
| Sécurité Keycloak | `Documentation/Keycloak.md` |
| Export du realm | `Documentation/keycloak/mediconnect-realm.json` |
| Collection Postman | `Documentation/MediConnect.postman_collection.json` |
| Diagrammes (architecture, séquences, classes) | `Documentation/Diagrams/` |
| Dossier technique | `Documentation/Dossier-Technique/` |
| Présentation | `Documentation/Presentation/` |
| Guide de l'équipe | `Documentation/MediConnect-Guide-Equipe.pdf` |
