
La réservation verrouille le médecin pendant la transaction. Elle refuse un créneau déjà occupé et tout chevauchement pour ce médecin ; l'annulation libère le créneau. Un rendez-vous annulé reste en base et le créneau peut être réservé à nouveau.

## Sécurité et communication

- Jeton Keycloak obligatoire (rôles du client `mediconnect-gateway`) ; Swagger et Actuator restent ouverts. `patient1` correspond à `P001`, `medecin1` à `M001`.
- Un patient réserve, consulte et annule uniquement ses propres rendez-vous ; un médecin voit ceux de ses créneaux et ne gère que sa fiche et ses créneaux.
- MS3 publie `RendezVousReserve` et `RendezVousAnnule` vers MS4 et MS7 (RabbitMQ).
- MS3 écoute `resultatDisponible.ms3` : un résultat `CRITIQUE` crée une demande prioritaire, visible sur `GET /api/appointments/requests` (médecin, admin) jusqu'à ce qu'elle soit marquée traitée (`PATCH /api/appointments/requests/{id}/done`).
- MS3 lit les traitements du patient dans MS4 (OpenFeign) ; si MS4 est arrêté, la réponse contient le message « Traitements indisponibles ».
- Les erreurs sont au format Problem Details. Tests : `mvn test` (H2, sans service externe).

L’intégration de MS3 à l’atelier est décrite dans [Atelier API Gateway](ATELIER_API_GATEWAY.md).

Les vérifications Eureka et Actuator sont décrites dans [Atelier Eureka et Actuator](ATELIER_EUREKA_ACTUATOR_MS3.md).

## Captures Swagger

### Vue générale de l'API
<img width="1917" height="867" alt="Capture d&#39;écran 2026-11-20 125913" src="https://github.com/user-attachments/assets/d221b6ee-806b-462b-b605-beff9ac7d5bc" />
<img width="1890" height="862" alt="Capture d&#39;écran 2026-11-20 125929" src="https://github.com/user-attachments/assets/90a433c5-bd51-470b-815a-c3f86d3a3014" />
<img width="1912" height="877" alt="Capture d&#39;écran 2026-11-20 125952" src="https://github.com/user-attachments/assets/61404b0d-d5f7-46d7-ac1b-715c921af62c" />





