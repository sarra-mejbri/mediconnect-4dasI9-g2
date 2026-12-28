# MS2 – Analyses médicales et laboratoires (MediConnect)

Spring Boot 3 · Java 17 · PostgreSQL · Swagger · Eureka · Config Server · Keycloak · OpenFeign · RabbitMQ

## Lancer
1. Démarrer PostgreSQL : utilisateur `postgres`, mot de passe `postgres`,
   puis créer la base une seule fois : `CREATE DATABASE ms2_analyses;`
2. Démarrer dans l'ordre : `eureka-server` (8761) → `config-server` (8888) → RabbitMQ (5672) et Keycloak (8180) → `ms2-analyses` (8082) → `gateway` (8080).
3. Les tables `laboratoire`, `demande_analyse`, `analyse` et `resultat` sont créées par Hibernate, puis remplies par `data.sql`.
4. Swagger : http://localhost:8082/swagger-ui.html
5. Via la Gateway : http://localhost:8080/api/labs

La configuration (base, JPA, Swagger) est dans
`config-server/src/main/resources/config/ms2-analyses.properties`.

## Modèle (diagramme de classes)
- `Laboratoire` 1 --- 0..* `DemandeAnalyse` (un laboratoire avec des demandes ne peut pas être supprimé : 409)
- `DemandeAnalyse` 1 --- 1..* `Analyse` (une demande ne passe à PRELEVEE / EN_COURS / TERMINEE qu'avec au moins une analyse : 409)
- `Analyse` 1 --- 0..1 `Resultat` (un second résultat pour la même analyse : 409)
- Enums : `StatutDemande` (EN_ATTENTE, PRELEVEE, EN_COURS, TERMINEE, ANNULEE), `Priorite` (NORMALE, URGENTE), `Interpretation` (NORMAL, ANORMAL, CRITIQUE)
- `Resultat.valeurs` est stocké en JSON (`jsonb` sous PostgreSQL).

## Endpoints (CRUD)
| Ressource | Endpoints |
|---|---|
| Laboratoire | `POST/GET /api/labs` (`?ville=`), `GET/PUT/DELETE /api/labs/{id}` |
| DemandeAnalyse | `POST /api/lab-requests?laboratoireId=`, `GET /api/lab-requests` (`?patientId=&statut=`), `GET /api/labs/{id}/lab-requests`, `GET/PUT/DELETE /api/lab-requests/{id}` |
| Analyse | `POST/GET /api/lab-requests/{demandeId}/analyses`, `GET /api/analyses`, `GET/PUT/DELETE /api/analyses/{id}` |
| Resultat | `POST/GET/PUT/DELETE /api/analyses/{analyseId}/result`, `GET /api/analyses/results` |

Codes : 201 + Location (création), 200, 204 (suppression), 400 (données invalides), 404 (introuvable), 409 (règle du diagramme non respectée).

## Sécurité (Keycloak)
| Action | Rôles |
|---|---|
| Consulter les laboratoires | tous les utilisateurs connectés |
| Créer / modifier / supprimer un laboratoire | ADMIN |
| Créer ou supprimer une demande, gérer ses analyses | MEDECIN, ADMIN |
| Changer le statut d'une demande | MEDECIN, LABORANTIN, ADMIN |
| Saisir, modifier, supprimer un résultat | LABORANTIN, ADMIN |
| Consulter demandes, analyses, résultat | MEDECIN, LABORANTIN, ADMIN ; PATIENT pour **ses** données seulement |

401 sans jeton, 403 si le rôle est insuffisant ou si les données sont celles d'un autre patient.

## Communication
- **OpenFeign → MS6** : à la création d'une demande, un patient hospitalisé donne la priorité `URGENTE`. MS6 arrêté : priorité `NORMALE`, pas d'erreur.
- **Resilience4j** (valeur ajoutée) sur cet appel : timeout, 2 essais, puis circuit ouvert 20 s après 4 échecs. État : http://localhost:8082/actuator/circuitbreakers
- **RabbitMQ, producteur** : un résultat saisi publie `ResultatDisponible` vers MS3, MS4, MS6 et MS7.
- **RabbitMQ, consommateur** : `admissionCreee.ms2` ; une admission `URGENCE` crée un bilan d'entrée `URGENTE`. Un `eventId` déjà traité est ignoré.

## Tests
`mvn test` : base H2, RabbitMQ et MS6 simulés, aucun service à démarrer.
