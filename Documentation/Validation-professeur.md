# Préparation de la validation — MediConnect

Ce guide transforme les points du courriel de validation en démonstration concrète pour le projet de rendez-vous médicaux.

## Vérifications demandées

| Point de validation | Élément à démontrer |
|---|---|
| CRUD de chaque ressource métier | Médecins, créneaux et rendez-vous |
| Découverte | L'API et l'API Gateway apparaissent dans Eureka |
| API Gateway | Les routes `/api/**`, `/actuator/**` et la définition OpenAPI passent par le port `8085` |
| Une seule machine | MySQL, Eureka, API, Keycloak si l'authentification est utilisée, et Gateway fonctionnent localement |
| Démonstration préparée | Importer la collection Postman et créer un médecin de démonstration avec des créneaux futurs avant la séance |

Les opérations métier sont sécurisées par JWT Keycloak. Préparer trois jetons valides (Admin, Médecin, Patient) avant la démonstration. Ne désactive pas la sécurité pour la validation.

## Démarrage local

Démarrer MySQL depuis XAMPP, puis ouvrir trois PowerShell à la racine `C:\Users\Sahbi Aouina\Desktop\rendez-vous_mediconnect`. Dans chaque terminal, définir Java 17 avant de lancer la commande du composant.

**Terminal 1 — Eureka**

```powershell
$env:JAVA_HOME = 'C:\Users\Sahbi Aouina\.jdks\ms-17.0.20.1'
Set-Location 'C:\Users\Sahbi Aouina\Desktop\rendez-vous_mediconnect'
.\mvnw.cmd -f Backend\eureka-server\pom.xml spring-boot:run
```

**Terminal 2 — API rendez-vous**

```powershell
$env:JAVA_HOME = 'C:\Users\Sahbi Aouina\.jdks\ms-17.0.20.1'
Set-Location 'C:\Users\Sahbi Aouina\Desktop\rendez-vous_mediconnect'
$env:SERVER_PORT = '8083'
.\mvnw.cmd -f Backend\pom.xml spring-boot:run
```

**Terminal 3 — API Gateway**

```powershell
$env:JAVA_HOME = 'C:\Users\Sahbi Aouina\.jdks\ms-17.0.20.1'
Set-Location 'C:\Users\Sahbi Aouina\Desktop\rendez-vous_mediconnect'
$env:GATEWAY_PORT = '8085'
.\mvnw.cmd -f Backend\api-gateway\pom.xml spring-boot:run
```

Si Keycloak n'est pas déjà démarré et configuré avec le realm `mediconnect`, les opérations CRUD protégées ne pourront pas être appelées avec un JWT valide. L'API attend par défaut l'issuer `http://localhost:8081/realms/mediconnect`; il faut que l'issuer configuré dans `KEYCLOAK_ISSUER_URI` corresponde au realm réellement utilisé.

Attendre que `RENDEZ-VOUS` soit affiché `UP` dans Eureka avant de tester la Gateway. En local, le cache du registre, l'actualisation des clients, le heartbeat et la réplication de l'état de l'API sont réglés à 5 secondes pour accélérer cette découverte. Si la Gateway démarre avant que l'API soit découverte, attendre son enregistrement puis actualiser Swagger; une réponse `503 Service Unavailable` signifie qu'aucune instance n'est encore disponible.

## Liens de contrôle

- [Tableau Eureka](http://localhost:8762/)
- [Registre Eureka — JSON](http://localhost:8762/eureka/apps)
- [Santé de l'API via Actuator](http://localhost:8083/actuator/health)
- [Santé de la Gateway via Actuator](http://localhost:8085/actuator/health)
- [Swagger classique — API directe](http://localhost:8083/swagger-ui/index.html)
- [OpenAPI classique — API directe](http://localhost:8083/v3/api-docs)
- [Swagger via API Gateway](http://localhost:8085/swagger-ui/index.html)
- [OpenAPI via API Gateway](http://localhost:8085/rendez-vous/v3/api-docs)
- [Keycloak local, si démarré](http://localhost:8081/)

Les deux Swagger présentent les mêmes opérations, mais le premier appelle le service sur `8083`, tandis que le second passe par la Gateway sur `8085`.
La définition OpenAPI utilise une base relative (`/`) pour que **Try it out** reste sur l'origine de la page Swagger ouverte.

## Scénario de démonstration

Importer `MediConnect-API-Gateway.postman_collection.json` dans Postman et renseigner `adminToken`, `doctorToken`, `patientToken` et `doctorUserId`. Dans `doctorUserId`, mettre le claim `userId` du JWT médecin, sinon `patientId`, sinon `sub`. Les jetons doivent être valides et porter les rôles attendus. Après chaque requête de création réussie, la collection enregistre automatiquement l'ID renvoyé dans `doctorId`, `slotId` ou `appointmentId`.

1. **Contrôler l'infrastructure** : ouvrir le tableau Eureka et confirmer les services `RENDEZ-VOUS` et `API-GATEWAY` en état `UP`; ouvrir ensuite les liens de santé.
2. **Préparer/montrer un médecin** : `GET /api/doctors`, créer un profil de démonstration avec `POST /api/doctors` (Admin), lire son ID, puis le modifier avec `PUT /api/doctors/{id}` (Admin). Pour montrer le `DELETE` physique, créer un profil temporaire séparé et le supprimer avant de lui associer un créneau.
3. **Montrer les créneaux** : créer deux créneaux futurs pour le médecin (`POST /api/doctors/{id}/slots`), lire la liste et un élément (`GET /api/doctors/{id}/slots`, `GET /api/slots/{id}`), modifier un créneau encore libre (`PUT /api/slots/{id}`), puis supprimer le second créneau libre (`DELETE /api/slots/{id}`).
4. **Montrer le rendez-vous** : avec le jeton Patient, réserver le premier créneau (`POST /api/appointments`), lire la liste et le rendez-vous (`GET /api/appointments`, `GET /api/appointments/{id}`), modifier le motif (`PUT /api/appointments/{id}`), puis l'annuler (`PATCH /api/appointments/{id}/cancel`).
5. **Expliquer la suppression** : `DELETE /api/appointments/{id}` est une annulation logique. Le rendez-vous reste visible dans l'historique, son statut devient `ANNULE` et le créneau est libéré. Un créneau lié à un rendez-vous historique ne peut pas être effacé physiquement; c'est une règle de conservation des données médicales.
6. **Vérifier le passage par la Gateway** : refaire les lectures disponibles sur `http://localhost:8085/api/...` ou dans Swagger via `8085`, et ouvrir `/rendez-vous/v3/api-docs` pour montrer l'agrégation OpenAPI.

Créer les données de démonstration avant la séance si le temps est limité. Utiliser des dates futures et des identifiants de comptes Keycloak de test; ne pas réutiliser de données personnelles réelles.

Pour montrer les suppressions physiques sans casser le scénario principal, utiliser des données temporaires : créer un médecin avec un `userId` de test distinct et le supprimer avant de lui créer un créneau; créer un créneau libre supplémentaire, le supprimer, puis créer le créneau conservé pour la réservation. Les requêtes de suppression sont rangées dans le dossier Postman **Suppressions physiques optionnelles**.

## Matrice CRUD

| Ressource | Créer | Lire | Modifier | Supprimer |
|---|---|---|---|---|
| Médecin | `POST /api/doctors` (Admin) | `GET /api/doctors`, `GET /api/doctors/{id}` | `PUT /api/doctors/{id}` (Admin) | `DELETE /api/doctors/{id}` (Admin, aucun créneau associé) |
| Créneau | `POST /api/doctors/{id}/slots` (Médecin propriétaire ou Admin) | `GET /api/doctors/{id}/slots`, `GET /api/slots/{id}` | `PUT /api/slots/{id}` (créneau libre) | `DELETE /api/slots/{id}` (créneau libre sans historique) |
| Rendez-vous | `POST /api/appointments` (Patient) | `GET /api/appointments`, `GET /api/appointments/{id}` | `PUT /api/appointments/{id}`, `PATCH /api/appointments/{id}/status` | `DELETE /api/appointments/{id}` (annulation logique) |

Les mêmes routes métier passent par la Gateway sur `http://localhost:8085`; le préfixe `/api` est conservé. L'en-tête `Authorization: Bearer <JWT>` doit être transmis pour les appels métier.
