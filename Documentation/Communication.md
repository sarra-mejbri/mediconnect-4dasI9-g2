# MediConnect – Contrat de communication entre microservices

Ce document fixe **comment les microservices se parlent**. Chacun code **sa partie dans son propre service**
en respectant ce contrat ; personne n'a besoin d'attendre les autres.

On reprend **exactement les formats vus en cours** (ateliers OpenFeign et RabbitMQ).

| Type | Quand | Outil (cours) |
|---|---|---|
| **Synchrone** | j'ai besoin d'une réponse tout de suite pour continuer | OpenFeign |
| **Asynchrone** | je préviens les autres d'un fait accompli, sans attendre de réponse | RabbitMQ (queues) |

---

## 1. Noms des services (Eureka)

| Service | `spring.application.name` | Port | Responsable |
|---|---|---|---|
| MS1 Médicaments | `ms1-medicaments` | 8085 | Bochra |
| MS2 Analyses | `ms2-analyses` | 8082 | Yassine |
| MS3 Rendez-vous | `ms3-rendez-vous` | 8083 | Rawen |
| MS4 Traitements | `ms4-traitements` | 8084 | Sarra |
| MS5 Gardes | `ms5-gardes` | 8081 | Bechir |
| MS6 Hospitalisation | `ms6-hospitalisation` | 8086 | Rania |
| MS7 Prédiction (Python) | `ms7-prediction` | 8087 | équipe |

---

## 2. Communication synchrone (OpenFeign)

### Format du cours
```
pom.xml                      spring-cloud-starter-openfeign
XxxApplication.java          @EnableFeignClients
client/Ms1Client.java        @FeignClient(name = "ms1-medicaments")  + @GetMapping(...)
dto/MedicamentDTO.java       seulement les champs utiles
service/...Service.java      appel du client dans un try/catch (repli si l'autre service est arrete)
```
On met **le nom Eureka** dans `name` (sans `url = "http://localhost:..."`) : l'adresse est retrouvée dans Eureka,
ce qui marche aussi dans Docker. Les appels Feign **ne passent pas par la Gateway**.

**Repli** : si l'appel échoue (service arrêté), on attrape l'exception et on continue avec la valeur par défaut
indiquée dans le tableau (pas d'erreur 500).

### Appels à réaliser (c'est l'**appelant** qui code tout)
| Appelant | Appelé | Endpoint réel appelé | Champs utiles (DTO) | Si l'appelé est arrêté |
|---|---|---|---|---|
| MS1 | MS7 | `GET /api/forecast/medications` | `medicamentId`, `demandePrevue`, `risqueRupture` | fiche affichée sans prévision |
| MS2 | MS6 | `GET /api/admissions?patientId={id}&statut=EN_COURS` | `id`, `type` (liste non vide = hospitalisé) | demande créée en priorité normale |
| MS3 | MS4 | `GET /api/treatments?patientId={id}` | `id`, `dateDebut`, `dateFin`, `statut` | message « traitements indisponibles » |
| MS4 | MS1 | `GET /api/medications/get/{id}` | `id`, `nom`, `dosage`, `forme` | prescription avec `medicamentId` seul |
| MS5 | MS1 | `GET /api/pharmacies/get/{id}` | `id`, `nom`, `adresse`, `ville`, `telephone` | garde affichée, nom « indisponible » |
| MS5 | MS6 | `GET /api/rooms/available` | `id`, `numero`, `service`, `type` | urgences affichées sans disponibilité |
| MS6 | MS3 | `POST /api/appointments` (corps : `patientId`, `creneauId`, `motif`) | `id` | sortie enregistrée, RDV « à planifier » |

> Ce sont les **vrais endpoints** du code actuel (ils diffèrent parfois du dossier technique).
> L'appelé n'a rien à coder : ces endpoints existent déjà, sauf `GET /api/forecast/medications` (MS7, à créer).

---

## 3. Communication asynchrone (RabbitMQ)

### Format du cours
```
pom.xml                         spring-boot-starter-amqp
application.properties          spring.rabbitmq.host / port / username / password
Producteur :
  producer/XxxProducer.java     rabbitTemplate.convertAndSend("nomQueue", message)
Consommateur :
  config/RabbitMQConfig.java    @Bean Queue  ->  new Queue("nomQueue", true)
  consumer/XxxConsumer.java     @RabbitListener(queues = "nomQueue")  public void recevoir(String message)
```

### Règle importante : une queue par consommateur
Si deux services écoutent **la même** queue, chaque message n'arrive qu'à **un seul** des deux.
Donc chaque consommateur a **sa propre queue** (`evenement.msX`) et le producteur envoie le message
**dans chaque queue** de la liste.
La queue est déclarée par le **consommateur** (`RabbitMQConfig`) ; le producteur l'envoie simplement par son nom.

### Catalogue des événements
Chaque microservice est **producteur ET consommateur** (règle du projet).

| Événement | Producteur | Publié quand | Queues (une par consommateur) |
|---|---|---|---|
| ReservationCreee | MS1 | une réservation est créée | `reservationCreee.ms7` |
| StockFaible | MS1 | un stock passe sous le seuil | `stockFaible.ms5`, `stockFaible.ms7` |
| ResultatDisponible | MS2 | un résultat d'analyse est saisi | `resultatDisponible.ms3`, `resultatDisponible.ms4`, `resultatDisponible.ms6`, `resultatDisponible.ms7` |
| RendezVousReserve | MS3 | un rendez-vous est réservé | `rendezVousReserve.ms4`, `rendezVousReserve.ms7` |
| RendezVousAnnule | MS3 | un rendez-vous est annulé | `rendezVousAnnule.ms4`, `rendezVousAnnule.ms7` |
| PrescriptionCreee | MS4 | un médecin ajoute une prescription | `prescriptionCreee.ms1` |
| PriseConfirmee | MS4 | une prise passe à `CONFIRMEE` | `priseConfirmee.ms7` |
| PriseOubliee | MS4 | une prise passe à `OUBLIEE` | `priseOubliee.ms7` |
| GardePlanifiee | MS5 | une garde est créée | `gardePlanifiee.ms7` |
| AdmissionCreee | MS6 | une admission est créée | `admissionCreee.ms2`, `admissionCreee.ms7` |
| SortieEnregistree | MS6 | une sortie est enregistrée | `sortieEnregistree.ms7` |

### Contenu des messages
Comme en cours, le message est une **`String`** ; elle contient un petit **JSON** pour que tout le monde
puisse la lire. Chaque message porte `eventId` (UUID unique) et `date`.

| Événement | Message (exemple) |
|---|---|
| ReservationCreee | `{"eventId":"…","date":"2026-12-20T10:00:00","medicamentId":3,"pharmacieId":1,"quantite":2}` |
| StockFaible | `{"eventId":"…","date":"…","medicamentId":3,"pharmacieId":1,"quantite":4,"seuilAlerte":10}` |
| ResultatDisponible | `{"eventId":"…","date":"…","demandeId":2,"patientId":"P001","interpretation":"NORMAL"}` |
| RendezVousReserve | `{"eventId":"…","date":"…","rdvId":5,"patientId":"P001","medecinId":"M001","debut":"2026-12-22T09:00:00"}` |
| RendezVousAnnule | `{"eventId":"…","date":"…","rdvId":5,"patientId":"P001"}` |
| PrescriptionCreee | `{"eventId":"…","date":"…","prescriptionId":6,"traitementId":2,"patientId":"P001","medicamentId":3,"frequenceParJour":2}` |
| PriseConfirmee / PriseOubliee | `{"eventId":"…","date":"…","priseId":7,"patientId":"P001","medicamentId":3,"datePrevue":"2026-12-20T08:00:00"}` |
| GardePlanifiee | `{"eventId":"…","date":"…","gardeId":12,"pharmacieId":1,"zone":"Tunis Centre","dateGarde":"2026-12-24","heureDebut":"20:00","heureFin":"08:00"}` |
| AdmissionCreee | `{"eventId":"…","date":"…","admissionId":4,"patientId":"P001","type":"URGENCE"}` |
| SortieEnregistree | `{"eventId":"…","date":"…","admissionId":4,"patientId":"P001","type":"DOMICILE"}` |

`interpretation` vaut `NORMAL`, `ANORMAL` ou `CRITIQUE` ; le `type` d'admission vaut `URGENCE` ou `PROGRAMMEE`.

### Réaction des consommateurs
| Consommateur | Queue écoutée | Réaction |
|---|---|---|
| MS1 | `prescriptionCreee.ms1` | calcule le stock total du médicament (toutes pharmacies) ; s'il est sous le seuil d'alerte d'au moins une pharmacie, publie `StockFaible` pour cette pharmacie |
| MS2 | `admissionCreee.ms2` | si `type` = `URGENCE` : crée une `DemandeAnalyse` de priorité `URGENTE`, statut `EN_ATTENTE`, pour le patient (bilan d'entrée) ; sinon ignore |
| MS3 | `resultatDisponible.ms3` | si `interpretation` = `CRITIQUE` : enregistre une `DemandeRendezVous` prioritaire (patientId, motif « Résultat d'analyse critique », date), visible par les médecins ; sinon ignore |
| MS4 | `resultatDisponible.ms4` | crée un `Rappel` de type `RESULTAT` pour le patient |
| MS4 | `rendezVousReserve.ms4` | crée un `Rappel` de type `RENDEZ_VOUS` |
| MS4 | `rendezVousAnnule.ms4` | crée un `Rappel` de type `RENDEZ_VOUS` (« rendez-vous annulé ») |
| MS5 | `stockFaible.ms5` | enregistre une `AlerteStock` (pharmacieId, medicamentId, quantite, date) ; les pharmacies de garde concernées renvoient `stockFaible: true` pendant 24 h |
| MS6 | `resultatDisponible.ms6` | si `interpretation` = `CRITIQUE` : enregistre une `AlerteHospitalisation` (patientId, demandeId, date) visible par les médecins — **pas** d'admission automatique (évite une boucle avec MS2) |
| MS7 | les 10 queues `.ms7` | enregistre l'événement pour ses statistiques, prévisions et recommandations |

Un événement mal formé est ignoré (try/catch + log) : le consommateur ne doit jamais planter.

---

## 4. Travail de chacun

| Service | Feign (j'appelle) | Je publie | J'écoute (queues à déclarer) |
|---|---|---|---|
| **MS1** Bochra | MS7 | ReservationCreee ; StockFaible (`.ms5` + `.ms7`) | `prescriptionCreee.ms1` |
| **MS2** Yassine | MS6 | ResultatDisponible (`.ms3`, `.ms4`, `.ms6`, `.ms7`) | `admissionCreee.ms2` |
| **MS3** Rawen | MS4 | RendezVousReserve, RendezVousAnnule | `resultatDisponible.ms3` |
| **MS4** Sarra ✔ | MS1 | PrescriptionCreee, PriseConfirmee, PriseOubliee | `resultatDisponible.ms4`, `rendezVousReserve.ms4`, `rendezVousAnnule.ms4` |
| **MS5** Bechir | MS1, MS6 | GardePlanifiee | `stockFaible.ms5` |
| **MS6** Rania | MS3 | AdmissionCreee (`.ms2` + `.ms7`), SortieEnregistree | `resultatDisponible.ms6` |
| **MS7** équipe ✔ | — | — | les 10 queues `.ms7` |

Modèle à copier : MS4 (`config/RabbitMQConfig.java`, `producer/PriseProducer.java`, `consumer/EvenementConsumer.java`).

## 5. Tester seul, sans attendre les autres
- **Feign** : lancer Eureka + son service + le service appelé → la réponse contient les infos de l'autre service.
  Arrêter le service appelé → la réponse marche encore avec la valeur de repli.
- **Producteur** : RabbitMQ Management (http://localhost:15672, guest/guest) → *Queues* → le message apparaît
  dans la queue (si le consommateur n'est pas lancé, créer la queue à la main avec le même nom, *Durable*).
- **Consommateur** : *Queues* → sa queue → *Publish message* → coller un exemple de message du tableau ci-dessus
  → vérifier la réaction (log, ligne en base).

## 6. Organisation Git
Une branche par personne (`ms4-communication`, `ms1-communication`, …) → pull request vers `main`.
