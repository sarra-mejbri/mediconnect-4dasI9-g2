# MS5 - Gardes et urgences

Microservice de Bechir Belgaied pour MediConnect.

- Java 17, Spring Boot 3.3.5 et Spring Cloud 2023.0.3
- PostgreSQL (choix actualise pour MS5)
- Eureka, Config Server, API Gateway et Actuator
- Swagger UI : `http://localhost:8081/swagger-ui.html`

## Configuration

Le service ne conserve localement que son nom, son port et l'adresse du Config Server.
La configuration PostgreSQL se trouve dans
`Backend/config-server/src/main/resources/config/ms5-gardes.properties`.

Valeurs par defaut :

| Parametre | Valeur |
|---|---|
| Base | `ms5_gardes` |
| Utilisateur | `postgres` |
| Mot de passe | `postgres` |

Ces valeurs peuvent etre remplacees avec `MS5_DB_URL`, `MS5_DB_USERNAME` et
`MS5_DB_PASSWORD`.

Creer la base avant le premier lancement :

```sql
CREATE DATABASE ms5_gardes;
```

## Ordre de lancement

1. PostgreSQL
2. `Backend/config-server` (port 8888)
3. `Backend/eureka-server` (port 8761)
4. `Backend/ms5-gardes` (port 8081)
5. `Backend/gateway` (port 8080)

## Contrat principal

| Methode | Endpoint | Resultat attendu |
|---|---|---|
| GET | `/api/on-call/pharmacies?zone=Centre-ville&date=2026-11-28` | gardes de la zone a la date demandee |
| GET | `/api/on-call/emergency-services?lat=36.8065&lng=10.1815&rayonKm=50` | urgences triees par distance |
| POST | `/api/on-call/shifts` | `201 Created` et en-tete `Location` |
| DELETE | `/api/on-call/shifts/{id}` | `204 No Content` |

CRUD complementaire :

- `/api/zones`
- `/api/on-call/shifts`
- `/api/emergency-services`

Exemple de creation d'une garde :

```json
{
  "pharmacieId": 25,
  "zoneId": 1,
  "date": "2026-11-28",
  "heureDebut": "08:00:00",
  "heureFin": "20:00:00"
}
```

## Verification de la seance 5

| Verification | URL |
|---|---|
| Configuration centralisee | `http://localhost:8888/ms5-gardes/default` |
| Enregistrement Eureka | `http://localhost:8761` (`MS5-GARDES` doit etre `UP`) |
| Informations Actuator | `http://localhost:8081/actuator/info` |
| Sante du service et de PostgreSQL | `http://localhost:8081/actuator/health` |
| Appel direct | `http://localhost:8081/api/zones` |
| Appel via Gateway | `http://localhost:8080/api/zones` |

## Validation 2

Les routes métier exigent un jeton Keycloak. Dans Swagger, utiliser **Authorize** avec le JWT.
Les rôles proviennent de `resource_access.mediconnect-gateway.roles`.
Les cinq rôles peuvent consulter. ADMIN gère zones et urgences. ADMIN et PHARMACIEN
peuvent créer, modifier et supprimer une garde. Les erreurs sont au format Problem Details.

La création d'une garde publie `GardePlanifiee` sur `gardePlanifiee.ms7` après validation
de la transaction. Si RabbitMQ est indisponible, la garde reste enregistrée et l'échec
est journalisé. Le consommateur `stockFaible.ms5` conserve les alertes par identifiant
d'événement. `stockFaible` vaut true pendant 24 h à partir de la date du message.

MS5 transmet le jeton à MS1 et MS6. Les gardes incluent les coordonnées de la pharmacie
(`nomPharmacie` vaut « indisponible » en cas d'échec). La recherche d'urgences inclut
`chambresDisponibles`, total de MS6, ou null si MS6 est inaccessible. Ce nombre ne
mesure pas la capacité d'un hôpital particulier.

Pour la démonstration, démarrer aussi Keycloak, RabbitMQ, MS1 et MS6. Les paramètres
`RABBITMQ_HOST` et `KEYCLOAK_JWK_URI` sont définis dans Docker Compose. Pour les données
de test, rechercher Centre-ville le 2026-12-05. Les pharmacies sont celles de MS1.

## Valeur ajoutée I5 — Traçage distribué avec Zipkin

Micrometer Tracing et Brave transmettent le contexte W3C entre la Gateway, MS5 et MS1.
En démo, toutes les requêtes sont échantillonnées. Les variables `TRACING_PROBABILITY` et
`ZIPKIN_ENDPOINT` définissent le taux et l'adresse du collecteur.

1. Reconstruire les JAR de gateway, MS1 et MS5 puis démarrer le projet avec Compose.
2. Sur [Gardes](http://localhost:4200/gardes), choisir Centre-ville et le 05/12/2026.
3. Dans [Zipkin](http://localhost:9411/zipkin/), sélectionner `ms5-gardes` puis lancer
   la recherche. Ouvrir la trace de `GET /api/on-call/pharmacies`.
4. Montrer l'identifiant commun et les durées de Gateway, MS5 et MS1. MS5 appelle
   `GET /api/pharmacies/get/1` pour les coordonnées. Les durées imbriquées se recouvrent.

## Tests

Depuis `Backend/ms5-gardes`, exécuter `mvn test`. Les tests utilisent H2 et des
simulations des services externes.
