# MS1 - Médicaments et Pharmacies (MediConnect)

Projet Spring Boot respectant le programme du module **Architecture des Systèmes d'Information (4 DAS I9)**.

---

## 1. Structure du Projet

L'architecture suit strictement le découpage en couches classique :
```
com.mediconnect.medicaments/
├── entity/                     # Entités JPA + Lombok
│   ├── Pharmacie.java
│   ├── Medicament.java
│   ├── Stock.java
│   ├── Reservation.java
│   └── StatutReservation.java
├── repository/                 # Interfaces JpaRepository avec Keywords
│   ├── PharmacieRepository.java
│   ├── MedicamentRepository.java
│   ├── StockRepository.java
│   └── ReservationRepository.java
├── service/                    # Couche métier (Interface + Implémentation)
│   ├── IPharmacieService.java / PharmacieServiceImpl.java
│   ├── IMedicamentService.java / MedicamentServiceImpl.java
│   ├── IStockService.java / StockServiceImpl.java
│   └── IReservationService.java / ReservationServiceImpl.java
├── controller/                 # Contrôleurs REST
│   ├── PharmacieController.java
│   ├── MedicamentController.java
│   ├── StockController.java
│   └── ReservationController.java
└── Ms1MedicamentsApplication.java
```

---

## 2. Entités JPA & Relations

* **`Pharmacie`** : `id`, `nom`, `adresse`, `ville`, `telephone`
  * `@OneToMany(mappedBy = "pharmacie")` vers `Stock`
* **`Medicament`** : `id`, `nom`, `dosage`, `forme`, `surOrdonnance`
  * `@OneToMany(mappedBy = "medicament")` vers `Stock`
* **`Stock`** : `id`, `quantite`, `seuilAlerte`, `majLe`
  * `@ManyToOne` vers `Pharmacie`
  * `@ManyToOne` vers `Medicament`
  * `@OneToMany(mappedBy = "stock")` vers `Reservation`
* **`Reservation`** : `id`, `patientId`, `quantite`, `creeLe`, `statut`
  * `@ManyToOne` vers `Stock`
  * `StatutReservation` : `EN_ATTENTE`, `CONFIRMEE`, `RETIREE`, `ANNULEE`

---

## 3. Méthodes Dérivées (Keywords Spring Data JPA)

Conformément au **Chapitre 11** du cours, les repositories utilisent les mots-clés suivants :

* **`PharmacieRepository`** :
  * `findByNom(String nom)`
  * `findByNomContaining(String nom)`
  * `findByVille(String ville)`
  * `findByVilleAndNomContaining(String ville, String nom)`
* **`MedicamentRepository`** :
  * `findByNomContaining(String nom)`
  * `findByForme(String forme)`
  * `findBySurOrdonnance(boolean surOrdonnance)`
  * `findByNomContainingAndSurOrdonnance(String nom, boolean surOrdonnance)`
* **`StockRepository`** :
  * `findByPharmacieId(Long pharmacieId)`
  * `findByMedicamentId(Long medicamentId)`
  * `findByPharmacieIdAndMedicamentId(Long pharmacieId, Long medicamentId)`
  * `findByQuantiteLessThanEqual(int seuil)` *(pour détecter les alertes de stock faible)*
* **`ReservationRepository`** :
  * `findByPatientId(String patientId)`
  * `findByStatut(StatutReservation statut)`
  * `findByPatientIdAndStatut(String patientId, StatutReservation statut)`
  * `findByOrderByCreeLeDesc()`

---

## 4. Endpoints REST du CRUD

Les endpoints sont exposés sur le port `8085` et accessibles via l'API Gateway sur le port `8080` :

### Pharmacies (`/api/pharmacies`)
* `POST /api/pharmacies/add` : Ajouter une pharmacie
* `PUT /api/pharmacies/update` : Mettre à jour une pharmacie
* `GET /api/pharmacies/get/{id}` : Récupérer une pharmacie par son ID
* `GET /api/pharmacies/all` : Récupérer toutes les pharmacies
* `DELETE /api/pharmacies/delete/{id}` : Supprimer une pharmacie
* `GET /api/pharmacies/by-ville/{ville}` : Recherche par ville (Keyword)

### Médicaments (`/api/medications`)
* `POST /api/medications/add` : Ajouter un médicament
* `PUT /api/medications/update` : Mettre à jour un médicament
* `GET /api/medications/get/{id}` : Récupérer un médicament par son ID
* `GET /api/medications/all` : Récupérer tous les médicaments
* `DELETE /api/medications/delete/{id}` : Supprimer un médicament
* `GET /api/medications/search/{nom}` : Recherche par nom contenant (Keyword)
* `GET /api/medications/forme/{forme}` : Filtrer par forme (Keyword)

### Stocks (`/api/stocks`)
* `POST /api/stocks/add` : Ajouter un stock
* `POST /api/stocks/affecter/{idPharmacie}/{idMedicament}` : Affecter un stock à une pharmacie et un médicament
* `PUT /api/stocks/update` : Mettre à jour un stock
* `GET /api/stocks/get/{id}` : Récupérer un stock
* `GET /api/stocks/all` : Récupérer tous les stocks
* `DELETE /api/stocks/delete/{id}` : Supprimer un stock
* `GET /api/stocks/faibles/{seuil}` : Récupérer les stocks sous le seuil d'alerte (Keyword)
* `GET /api/stocks/pharmacie/{idPharmacie}` : Récupérer les stocks d'une pharmacie (Keyword)

### Réservations (`/api/reservations`)
* `POST /api/reservations/add/{idStock}` : Créer une réservation (vérifie et décrémente automatiquement le stock)
* `PUT /api/reservations/update` : Mettre à jour une réservation
* `GET /api/reservations/get/{id}` : Récupérer une réservation
* `GET /api/reservations/all` : Récupérer toutes les réservations
* `DELETE /api/reservations/delete/{id}` : Supprimer une réservation (restitue le stock si active)
* `PUT /api/reservations/changer-statut/{id}/{statut}` : Changer le statut (si `ANNULEE`, le stock est restitué)
* `GET /api/reservations/patient/{patientId}` : Réservations d'un patient (Keyword)
* `GET /api/reservations/statut/{statut}` : Réservations par statut (Keyword)

---

## 5. Configuration & Infrastructure (Séance 5)

* **`application.properties` (MS1)** :
  ```properties
  spring.application.name=ms1-medicaments
  server.port=8085
  spring.config.import=optional:configserver:http://localhost:8888
  ```
* **Config Server** : `Backend/config-server/src/main/resources/config/ms1-medicaments.properties` (MySQL `mediconnect_ms1`, JPA, Swagger, Actuator)
* **API Gateway** : Route `ms1-medicaments` (`lb://ms1-medicaments`) + Swagger unifié sur `http://localhost:8080/swagger-ui.html`

### Ordre de démarrage
1. MySQL (XAMPP)
2. `EurekaServerApplication` (`8761`)
3. `ConfigServerApplication` (`8888`)
4. `Ms1MedicamentsApplication` (`8085`)
5. `GatewayApplication` (`8080`)

### Vérifications validées
| Vérification | URL | Résultat observé |
|---|---|---|
| Service enregistré (Eureka) | `http://localhost:8761` | `MS1-MEDICAMENTS` en statut **UP** (`ms1-medicaments:8085`) |
| Config servie (Config Server) | `http://localhost:8888/ms1-medicaments/default` | JSON retournant `ms1-medicaments.properties` + `application.properties` |
| Config lue par MS1 | `http://localhost:8085/actuator/info` | `"source": "config-server"` |
| Santé + base MySQL | `http://localhost:8085/actuator/health` | `"status": "UP"`, composant `db` (`MySQL`) en `UP` |
| Routage Gateway & Swagger | `http://localhost:8080/api/medications/all` / `http://localhost:8080/swagger-ui.html` | Données JSON routées via le port `8080` et définition `MS1 Médicaments` visible |

---

## 6. Communication & Sécurité

Contrat commun : `Documentation/Communication.md` et `Documentation/Keycloak.md`.

### OpenFeign (MS1 → MS7)
`GET /api/medications/{id}/availability` : disponibilité par pharmacie, avec `demandePrevue` et `risqueRupture` lus dans MS7.
Si MS7 est arrêté ou n'a pas de données, ces deux champs sont `null` et la fiche reste affichée.

### RabbitMQ
| Sens | Événement | Queue(s) | Quand |
|---|---|---|---|
| Publie | ReservationCreee | `reservationCreee.ms7` | une réservation est créée |
| Publie | StockFaible | `stockFaible.ms5`, `stockFaible.ms7` | un stock passe sous son seuil (`quantite <= seuilAlerte`) |
| Écoute | PrescriptionCreee (MS4) | `prescriptionCreee.ms1` | stock total du médicament sous le seuil d'une pharmacie → publie StockFaible |

### Droits par rôle (Keycloak)
| Action | Rôles |
|---|---|
| Lire médicaments, pharmacies, stock d'une pharmacie, disponibilité | tous les rôles |
| Lire tous les stocks et les stocks faibles | PHARMACIEN, ADMIN |
| Créer / modifier / supprimer médicaments et stocks | PHARMACIEN, ADMIN |
| Créer / modifier / supprimer pharmacies | ADMIN |
| Réserver, voir et annuler une réservation | PATIENT (les siennes), PHARMACIEN, ADMIN |
| Lister toutes les réservations, confirmer, retirer, modifier, supprimer | PHARMACIEN, ADMIN |

`GET /api/medications/get/{id}` et `GET /api/pharmacies/get/{id}` sont accessibles sans token en appel direct,
car MS4 et MS5 les lisent avec OpenFeign. Par la Gateway, le token reste obligatoire.

### Règles de réservation
- Une seule réservation en cours (`EN_ATTENTE` ou `CONFIRMEE`) par patient pour le même stock, sinon **409**.
- Stock insuffisant : **409**. Quantité inférieure à 1 : **400**.
- Cycle : `EN_ATTENTE` → `CONFIRMEE` → `RETIREE`, ou `ANNULEE` avant le retrait ; tout autre changement : **409**.
- Le stock est décrémenté dès la réservation ; il est restitué si elle est annulée.

### Erreurs (Problem Details, RFC 9457)
Toutes les erreurs sont renvoyées en `application/problem+json` : `type`, `title`, `status`, `detail`, `instance`, `timestamp`,
et `message` (copie de `detail`, affichée par le front).

| Code | Cas |
|---|---|
| 400 | quantité inférieure à 1, JSON illisible, paramètre du mauvais type |
| 401 | token absent, expiré ou invalide |
| 403 | rôle insuffisant, ou données d'un autre patient |
| 404 | médicament, pharmacie, stock ou réservation introuvable |
| 409 | stock insuffisant, réservation en double, changement de statut impossible |

### Cache Redis (valeur ajoutée)
Les fiches et les listes complètes de médicaments et de pharmacies sont gardées en mémoire dans Redis :
les lectures répétées, y compris celles de MS4 et MS5, n'interrogent plus MySQL.

| Point | Choix |
|---|---|
| En cache | `get/{id}` et `all` des médicaments et des pharmacies |
| Jamais en cache | stocks, réservations et disponibilité : la quantité doit être exacte |
| Mise à jour | ajouter, modifier ou supprimer vide le cache concerné (`@CacheEvict`) |
| Durée de vie | 10 minutes (une modification faite directement dans MySQL n'est visible qu'après ce délai) |
| Redis arrêté | MS1 continue avec MySQL et écrit un avertissement dans les logs |

Démonstration avec Docker :
1. Ouvrir deux fois la page Médicaments.
2. `docker exec redis redis-cli keys "ms1:*"` : les clés du catalogue.
3. http://localhost:8085/actuator/metrics/cache.gets?tag=result:hit : le nombre de lectures servies par Redis.
4. Modifier un médicament : ses clés disparaissent, la lecture suivante renvoie la nouvelle valeur.
5. `docker stop redis` : l'application continue de fonctionner.

Sans Docker, Redis est attendu sur `localhost:6379` ; il reste facultatif.

### Tests
`mvn test` : base H2, RabbitMQ et MS7 simulés (aucun service à démarrer). `CacheCatalogueTest` vérifie les règles du
cache et `RedisArreteTest` le fonctionnement sans Redis.
