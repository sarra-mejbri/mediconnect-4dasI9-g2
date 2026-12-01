# API Gateway MediConnect

La Gateway est le point d'entrée HTTP du service de rendez-vous. Elle s'enregistre dans Eureka, découvre l'API `RENDEZ-VOUS`, puis répartit les appels entre ses instances disponibles. La Gateway n'authentifie pas les utilisateurs à la place du backend : elle transmet le JWT et le service continue de vérifier le jeton ainsi que les rôles.

## Démarrage

Démarrer les composants dans cet ordre depuis la racine du projet :

1. Eureka : `.\mvnw.cmd -f Backend\eureka-server\pom.xml spring-boot:run` (port `8762`).
2. MySQL et l'API : `.\mvnw.cmd -f Backend\pom.xml spring-boot:run` (port `8083`).
3. La Gateway : `.\mvnw.cmd -f Backend\api-gateway\pom.xml spring-boot:run` (port `8085`).

L'API doit apparaître dans le tableau Eureka sur http://localhost:8762/ sous le nom `RENDEZ-VOUS`. En local, l'API et la Gateway annoncent `127.0.0.1` par défaut (`EUREKA_INSTANCE_IP` permet de définir une autre adresse). Le tiret est intentionnel : le nom avec un underscore (`RENDEZ_VOUS`) ne forme pas un hôte valide dans l'URI `lb://` et provoque une erreur 500 avant même l'appel au backend.

| Chemin reçu par la Gateway | Destination |
|---|---|
| `/api/**` | `lb://RENDEZ-VOUS`, même chemin transmis au backend |
| `/actuator/**` | `lb://RENDEZ-VOUS`, mêmes contrôles Actuator que le backend |
| `/rendez-vous/v3/api-docs` | `lb://RENDEZ-VOUS/v3/api-docs` (le préfixe `/rendez-vous` est retiré) |

Les routes explicites évitent d'exposer automatiquement chaque service du registre Eureka. Le load balancer Spring Cloud choisit les instances découvertes; sans stratégie personnalisée, il utilise Round Robin.

## Swagger unifié

Le portail est servi par http://localhost:8085/swagger-ui.html. Il agrège la spécification du service disponible sur `/rendez-vous/v3/api-docs`. La configuration Swagger ajoute `?v=2` pour éviter de réutiliser une ancienne définition en cache. Les pages Swagger et OpenAPI sont accessibles sans JWT. Dans Swagger, cliquer sur **Authorize** et coller un JWT Keycloak pour appeler les opérations protégées.

La définition OpenAPI utilise une URL de serveur relative (`/`). Ainsi, le bouton **Try it out** de la page ouverte sur `8085` appelle la Gateway, tandis que celui de la page directe sur `8083` appelle le backend.

## Appels et sécurité

Toutes les routes d'API exposées par le backend restent inchangées. Par exemple, `GET http://localhost:8085/api/doctors` appelle `GET /api/doctors` dans `RENDEZ-VOUS`. Envoyer l'en-tête `Authorization: Bearer <JWT>` pour les opérations métier. Les restrictions par rôle et par propriétaire sont toujours appliquées par le backend.

La collection Postman `MediConnect-API-Gateway.postman_collection.json` contient les opérations CRUD de validation via la Gateway, plus des requêtes de santé, OpenAPI et registre Eureka. Définir `gatewayUrl` à `http://localhost:8085`, puis renseigner les jetons `adminToken`, `doctorToken`, `patientToken` et `doctorUserId`.

## Préparation OpenFeign

Le backend inclut `spring-cloud-starter-openfeign`, `spring-cloud-starter-loadbalancer` et `@EnableFeignClients`, conformément aux étapes de l'atelier. MediConnect ne possède actuellement qu'un service métier de rendez-vous, donc aucun client `@FeignClient` n'est déclaré : il n'y a pas de second service à appeler. Lorsqu'un autre service métier sera ajouté, un client Feign pourra le découvrir par son nom Eureka.
