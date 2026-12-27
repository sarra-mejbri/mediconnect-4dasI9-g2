# MS2 – Analyses médicales et laboratoires (MediConnect)

Spring Boot 3 · Java 17 · PostgreSQL · Swagger · Eureka · Config Server

## Lancer
1. Démarrer PostgreSQL : utilisateur `postgres`, mot de passe `postgres`,
   puis créer la base une seule fois : `CREATE DATABASE ms2_analyses;`
2. Démarrer dans l'ordre : `eureka-server` (8761) → `config-server` (8888) → `ms2-analyses` (8082) → `gateway` (8080).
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
