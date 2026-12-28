# Atelier API Gateway pour MS3

## Partie 1 Découverte du service

MS3 porte le nom `ms3-rendez-vous` et écoute sur le port 8083 par défaut. Son `pom.xml` contient le client Eureka et la classe `RendezVousMediconnectApplication` porte `@EnableDiscoveryClient`.

Le serveur Eureka est attendu à `http://localhost:8761/eureka/`. La variable `EUREKA_URL` permet de changer cette adresse. Le Config Server peut aussi fournir les propriétés du service.

## Partie 2 Route statique

La cible statique de MS3 est `http://localhost:8083`. Dans le projet, les chemins de l’API restent `/api/doctors`, `/api/slots` et `/api/appointments` via la Gateway.

La route statique se configure dans la Gateway. Utiliser ces mêmes chemins pour comparer les approches.

## Partie 3 Route dynamique

La Gateway du projet utilise `lb://ms3-rendez-vous` pour les chemins de l’API. Le nom correspond à `spring.application.name` dans MS3.

Pour observer la stratégie de répartition, consulter les journaux de la Gateway pendant les appels. Le choix d’une stratégie pour les appels entrants se fait dans la Gateway. Une seule instance ne permet pas de constater la répartition entre plusieurs instances.

## Partie 4 Documentation et requêtes

Swagger MS3 est disponible à `http://localhost:8083/swagger-ui.html` et son document OpenAPI à `http://localhost:8083/v3/api-docs` lorsque MS3 démarre.

Le portail de la Gateway référence MS3 à `http://localhost:8080/ms3-rendez-vous/v3/api-docs`. Le portail est disponible à `http://localhost:8080/swagger-ui.html` lorsque la Gateway démarre.

Importer `postman-ms3-gateway.json` dans Postman. La variable `gatewayUrl` permet d’adapter l’adresse. Renseigner aussi la variable `token` avec un jeton Keycloak (voir `Documentation/Keycloak.md`) : sans jeton, la Gateway et MS3 répondent 401. Les requêtes vérifient le statut 200 et la présence d’une liste JSON. Les exécuter après démarrage de MS3, d’Eureka et de la Gateway.
