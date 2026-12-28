# Eureka et Actuator pour MS3

## Démarrage

1. Démarrer MySQL et la base `rendezvous_db`.
2. Démarrer Eureka sur le port 8761, puis le Config Server si utilisé.
3. Démarrer `RendezVousMediconnectApplication` dans IntelliJ. MS3 écoute sur le port 8083 et s’enregistre sous `ms3-rendez-vous`.
4. Démarrer la Gateway pour les appels sur le port 8080.

`EUREKA_URL` permet de choisir un autre serveur de découverte. `SERVER_PORT` permet de lancer une seconde instance de MS3 sur un autre port.

## Vérifications

| Vérification | Adresse |
| --- | --- |
| Tableau Eureka | http://localhost:8761/ |
| Santé de MS3 | http://localhost:8083/actuator/health |
| Informations de MS3 | http://localhost:8083/actuator/info |
| Métriques de MS3 | http://localhost:8083/actuator/metrics |
| Requêtes HTTP | http://localhost:8083/actuator/metrics/http.server.requests |
| Swagger Gateway | http://localhost:8080/swagger-ui.html |
| OpenAPI MS3 via Gateway | http://localhost:8080/ms3-rendez-vous/v3/api-docs |

Le composant `rendezVousDatabase` vérifie la connexion MySQL. Une connexion valide donne `UP`. Une connexion indisponible donne `DOWN`. Les informations et métriques dépendent des points de terminaison disponibles dans la configuration de l’application.

Après un appel à `GET http://localhost:8080/api/doctors` (avec un jeton Keycloak), consulter la métrique `http.server.requests`. Les mesures disponibles dépendent des requêtes déjà reçues par MS3.

## Plusieurs instances

Pour une démonstration locale, créer une seconde configuration de lancement IntelliJ avec `SERVER_PORT=8093`. Les deux instances doivent utiliser la même base de démonstration. Observer leur présence dans Eureka et les journaux de la Gateway pendant les appels.

La stratégie utilisée pour les appels entrants appartient à la Gateway. Les journaux de la Gateway permettent de vérifier quelle instance a répondu. Cette observation nécessite les services en cours d’exécution.

## Collection Postman

Importer `postman-ms3-gateway.json` pour les appels métier et `postman-ms3-observabilite.json` pour les vérifications directes de MS3. Adapter les URL si les ports locaux changent.
