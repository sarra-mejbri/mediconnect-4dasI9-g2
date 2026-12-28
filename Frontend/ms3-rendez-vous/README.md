# MediConnect · Angular 21

Interface de gestion des rendez-vous, patients, médecins, disponibilités,
spécialités, paiements et notifications.

## Démarrage

Avec une version de Node.js compatible avec Angular 21. Le proxy local expose
le backend MS3 sur le port 8083.

```powershell
npm install
npm start
```

Ouvrir [MediConnect](http://localhost:4303/), puis cliquer sur « Connecter MS3 »
dans le panneau en bas de la navigation.

Le mode connecté charge les médecins, leurs créneaux et les rendez-vous.
Réservation, modification de motif, confirmation, annulation et gestion des
médecins et créneaux appellent les routes MS3. Les patients, les paiements,
les notifications et les congés n'ont pas de route dans le MS3 actuel et
restent des données de démonstration.

La liste globale des créneaux est assemblée à partir de
`GET /api/doctors/{id}/slots`, seule route de liste déclarée par MS3.
L'identifiant du patient est saisi lors d'une réservation en mode connecté.
La modification d'un rendez-vous MS3 concerne le motif, son créneau reste fixe.

Swagger MS3 est disponible sur
[localhost:8083/swagger-ui/index.html](http://localhost:8083/swagger-ui/index.html)
quand le service backend est démarré.

## Vérifications

```powershell
npm run build
npm test -- --watch=false
```

Le test caméra et microphone demande l’autorisation du navigateur. Utiliser
localhost ou HTTPS. La téléconsultation Jitsi existante reste une démonstration
externe facultative.

Consulter [le bilan frontend](FRONTEND-CRUD.md) pour les fonctionnalités et
les modules qui attendent encore une route backend.
