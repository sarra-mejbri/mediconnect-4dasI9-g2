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
