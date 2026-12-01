# MS3 — Rendez-vous médicaux

API Spring Boot pour les médecins, les créneaux et les rendez-vous MediConnect.

## Organisation du projet

- `Backend/` : API de réservation, serveur `eureka-server` et `api-gateway`.
- `Frontend/` : réservé à la future application Angular; aucun frontend n'est développé pour le moment.
- `Documentation/` : aide, guide Keycloak, collection Postman et captures Swagger.

## Démarrage local

1. Créer la base MySQL :

   ```sql
   CREATE DATABASE rendezvous_db;
   ```

2. Configurer les variables d'environnement avant le démarrage :

   ```powershell
   $env:DB_URL = "jdbc:mysql://localhost:3306/rendezvous_db?serverTimezone=Africa/Tunis"
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "<mot-de-passe-mysql>"
   $env:KEYCLOAK_ISSUER_URI = "http://localhost:8081/realms/mediconnect"
   $env:EUREKA_SERVER_URL = "http://localhost:8762/eureka/"
   ```

   `KEYCLOAK_ISSUER_URI` doit être l'issuer exact du realm utilisé par le projet. L'API attend un JWT Keycloak. Les rôles `Patient`, `Médecin`/`Medecin`, `Doctor` et `Admin` sont lus depuis `realm_access.roles`, `resource_access.*.roles` ou `roles`. L'identifiant patient vient du claim `userId`, puis `patientId`, puis `sub`.

3. Démarrer MySQL et vérifier que la base `rendezvous_db` est disponible.

4. Démarrer le serveur Eureka inclus dans ce projet, depuis la racine du projet, dans un premier terminal :

   ```powershell
   .\mvnw.cmd -f Backend\eureka-server\pom.xml spring-boot:run
   ```

   Le tableau Eureka est disponible sur http://localhost:8762/.

5. Dans un deuxième terminal, toujours depuis la racine du projet, démarrer l'API de rendez-vous :

   ```powershell
   .\mvnw.cmd -f Backend\pom.xml spring-boot:run
   ```

   L'application s'enregistre dans Eureka sous le nom `RENDEZ-VOUS` et écoute sur le port `8083`. Le tiret dans ce nom permet de l'utiliser correctement comme hôte dans l'URI `lb://RENDEZ-VOUS` de la Gateway. Le schéma `rendezvous_db` est créé/mis à jour par JPA (`ddl-auto=update`).

6. Dans un troisième terminal, démarrer l'API Gateway :

   ```powershell
   .\mvnw.cmd -f Backend\api-gateway\pom.xml spring-boot:run
   ```

   La Gateway s'enregistre dans Eureka et écoute sur le port `8085`. Elle route `/api/**` et `/actuator/**` vers `RENDEZ-VOUS` avec le load balancing Eureka. Les appels protégés doivent conserver l'en-tête `Authorization: Bearer <JWT>` ; l'API de rendez-vous continue à valider le JWT et les rôles.

   Le portail Swagger agrégé est disponible sur http://localhost:8085/swagger-ui.html. L'API reste aussi directement disponible sur le port `8083` pour le diagnostic local.

## API Gateway et Swagger

- Portail unifié via la Gateway : http://localhost:8085/swagger-ui.html
- Spécification OpenAPI via la Gateway : http://localhost:8085/rendez-vous/v3/api-docs
- Swagger direct du service : http://localhost:8083/swagger-ui/index.html
- OpenAPI direct du service : http://localhost:8083/v3/api-docs

Dans Swagger, cliquer sur **Authorize** et coller le JWT Keycloak. Le portail et la spécification OpenAPI restent accessibles sans jeton ; les opérations API exigent un JWT. La Gateway transmet l'en-tête d'autorisation au backend, qui conserve le contrôle d'accès par rôle.
La définition OpenAPI utilise une base relative (`/`) : **Try it out** passe donc par le port `8085` depuis le Swagger Gateway et par `8083` depuis le Swagger direct.

La collection Postman dédiée aux appels CRUD via la Gateway se trouve dans `Documentation/MediConnect-API-Gateway.postman_collection.json`. Définir `gatewayUrl` à `http://localhost:8085`, puis renseigner les jetons `adminToken`, `doctorToken`, `patientToken` et l'identifiant de compte `doctorUserId`.

La procédure de validation préliminaire (CRUD des médecins, créneaux et rendez-vous, vérification Eureka et démonstration via la Gateway) est détaillée dans [`Documentation/Validation-professeur.md`](Documentation/Validation-professeur.md). La collection Postman Gateway couvre aussi les opérations CRUD.

Le backend inclut le starter OpenFeign, Eureka LoadBalancer et l'activation du scan `@EnableFeignClients` conformément à l'atelier. Le projet ne contient actuellement qu'un seul service métier (`RENDEZ-VOUS`), donc aucun client `@FeignClient` n'est déclaré pour éviter un appel circulaire vers lui-même. Un client pourra être ajouté lorsqu'un second service métier sera présent.

## Ateliers Eureka et Actuator appliqués à la réservation

Le serveur Eureka, l'API de réservation et l'API Gateway sont tous inclus dans ce dossier de projet. Démarrer MySQL, puis Eureka sur le port `8762`, l'API sur le port `8083` et enfin la Gateway sur le port `8085`. L'API et la Gateway s'enregistrent comme clients Eureka sous `RENDEZ-VOUS` et `API-GATEWAY`; le serveur local garde l'auto-préservation activée avec un seuil ajusté à `0.25` et un recalcul toutes les 10 secondes pour tenir compte rapidement d'une seule instance. Le cache du registre, l'actualisation des clients, le heartbeat et la réplication de l'état de l'API sont réglés à 5 secondes pour accélérer la découverte au démarrage. En production, rétablir les intervalles et le seuil standards.

1. Vérifier le service dans le [tableau Eureka](http://localhost:8762/) ou le [registre JSON](http://localhost:8762/eureka/apps).
2. Lire son état avec [`/actuator/health`](http://localhost:8083/actuator/health), directement ou via la Gateway à http://localhost:8085/actuator/health. Le composant personnalisé `rendezVousDatabase` vérifie l'accès à `rendezvous_db`; une connexion indisponible fait passer l'état global à `DOWN` et Eureka reçoit cet état. Le contrôle récursif de la découverte est désactivé pour qu'un registre initialement vide ne marque pas le service `DOWN`.
3. Consulter les renseignements sur l'application dans [`/actuator/info`](http://localhost:8083/actuator/info).
4. Ouvrir [`/actuator/metrics`](http://localhost:8083/actuator/metrics), puis [`http.server.requests`](http://localhost:8083/actuator/metrics/http.server.requests). Après des appels authentifiés à `/api/appointments`, la métrique affiche notamment le nombre de requêtes (`COUNT`) et leur durée maximale (`MAX`). Pour filtrer les réponses 200 de cette route : [requêtes 200](http://localhost:8083/actuator/metrics/http.server.requests?tag=uri:/api/appointments&tag=status:200).
5. Pour observer le réglage dynamique des logs, envoyer un `POST` à `http://localhost:8083/actuator/loggers/org.example.rendezvous_mediconnect.service.RendezVousService` avec `Authorization: Bearer <JWT_ADMIN>` et le corps `{"configuredLevel":"DEBUG"}`. Faire ensuite une réservation avec un JWT Patient et consulter le terminal; la demande de réservation apparaît en DEBUG. Remettre le niveau à `INFO` en renvoyant `{"configuredLevel":"INFO"}`.
6. Pour montrer plusieurs instances comme dans l'atelier Eureka, lancer une seconde instance sur un autre port : `$env:SERVER_PORT = "8086"`, puis `.\mvnw.cmd -f Backend\pom.xml spring-boot:run`. Elle apparaît aussi sous `RENDEZ-VOUS` avec un identifiant d'instance distinct.

Les endpoints santé, infos et métriques sont accessibles sans jeton. La modification des niveaux de logs exige un JWT avec le rôle `Admin`. Les opérations de réservation restent protégées par les rôles et autorisations habituels.

### Démonstration de l'état MySQL

Ouvrir d'abord [`/actuator/health`](http://localhost:8083/actuator/health) et vérifier `UP`. Pour reproduire l'étape de panne de l'atelier, arrêter brièvement MySQL depuis XAMPP/WAMP, actualiser l'endpoint et le tableau Eureka, puis redémarrer MySQL et vérifier le retour à `UP`. Cette manipulation interrompt aussi les autres applications qui utilisent ce même serveur MySQL.

### Endpoints de suivi

- [Tableau de bord Eureka](http://localhost:8762/)
- [Registre Eureka JSON](http://localhost:8762/eureka/apps)
- [Portail Swagger agrégé de la Gateway](http://localhost:8085/swagger-ui.html)
- [Santé via la Gateway](http://localhost:8085/actuator/health)
- [Santé de l'API et de la base](http://localhost:8083/actuator/health)
- [Informations de l'application](http://localhost:8083/actuator/info)
- [Liste des métriques](http://localhost:8083/actuator/metrics)
- [Métriques des requêtes HTTP](http://localhost:8083/actuator/metrics/http.server.requests)
- [Niveaux de logs](http://localhost:8083/actuator/loggers/org.example.rendezvous_mediconnect.service.RendezVousService)

## Endpoints

| Méthode | Endpoint | Accès |
|---|---|---|
| `GET` | `/api/doctors?specialite=&ville=` | Utilisateur authentifié |
| `GET` | `/api/doctors/{id}` | Utilisateur authentifié |
| `POST` | `/api/doctors` | Admin |
| `PUT` / `DELETE` | `/api/doctors/{id}` | Admin |
| `GET` | `/api/doctors/{id}/slots` | Utilisateur authentifié |
| `POST` | `/api/doctors/{id}/slots` | Médecin propriétaire ou Admin |
| `GET` | `/api/slots/{id}` | Utilisateur authentifié |
| `PUT` / `DELETE` | `/api/slots/{id}` | Médecin propriétaire ou Admin |
| `POST` | `/api/appointments` | Patient |
| `GET` | `/api/appointments` | Patient (ses RDV), Médecin (ses RDV), Admin (tous) |
| `GET` / `PUT` | `/api/appointments/{id}` | Patient propriétaire, Médecin concerné ou Admin |
| `PATCH` | `/api/appointments/{id}/status` | Médecin concerné ou Admin |
| `PATCH` | `/api/appointments/{id}/cancel` | Patient propriétaire, Médecin concerné ou Admin |
| `DELETE` | `/api/appointments/{id}` | Annulation logique, mêmes droits |

## Exemples Postman

Ajouter `Authorization: Bearer <JWT>` à chaque requête API.

Créer un médecin (Admin) :

```http
POST /api/doctors
Content-Type: application/json
```

```json
{
  "userId": "keycloak-doctor-sub",
  "nom": "Dr Sami Ben Ali",
  "specialite": "Cardiologie",
  "ville": "Tunis"
}
```

Créer un créneau (médecin concerné ou Admin) :

```http
POST /api/doctors/1/slots
Content-Type: application/json
```

```json
{
  "debut": "2027-01-15T09:00:00",
  "fin": "2027-01-15T09:30:00"
}
```

Réserver (Patient). `patientId` est déterminé à partir du JWT et ne doit pas être envoyé :

```http
POST /api/appointments
Content-Type: application/json
```

```json
{
  "creneauId": 1,
  "motif": "Consultation de suivi"
}
```

Annuler et conserver l'historique :

```http
PATCH /api/appointments/1/cancel
```

La réservation verrouille le médecin pendant la transaction. Elle refuse un créneau déjà occupé et tout chevauchement pour ce médecin ; l'annulation libère le créneau. Un rendez-vous annulé reste en base et le créneau peut être réservé à nouveau.

## Captures Swagger

### Vue générale de l'API

![Vue générale de Swagger avec les groupes de contrôleurs et les endpoints](Documentation/images/swagger-overview.png)

### Endpoints médecins et rendez-vous

![Endpoints CRUD des médecins, des créneaux et des rendez-vous](Documentation/images/swagger-doctors-appointments.png)

### Statuts et schémas de requête

![Endpoints de statut et d'annulation avec les schémas OpenAPI](Documentation/images/swagger-endpoints-schemas.png)
