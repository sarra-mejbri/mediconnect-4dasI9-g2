# MediConnect · Phase frontend

Angular 21, composants autonomes, routes Angular, formulaires réactifs et
données locales en mémoire. Cette phase ne connecte aucun service MS3 et ne
modifie pas la base de données. Les changements de démonstration sont perdus
au rechargement de la page. Le bouton de réinitialisation recharge les exemples.

## Lancement

Depuis ce dossier, exécuter `npm install`, puis `npm start`.
Ouvrir http://localhost:4303/. Pour vérifier, exécuter `npm run build` et
`npm test -- --watch=false`.

## Fonctionnalités

- Rendez-vous · réservation, détails, modification du motif et du créneau,
  confirmation, annulation confirmée, clôture, recherche, statut, tri et pagination.
- Patients · ajout, modification, désactivation, recherche et historique.
- Médecins et spécialités · ajout, modification, recherche et désactivation
  ou suppression selon les relations existantes.
- Disponibilités · créneaux, repos, congés, filtre médecin, calendrier et
  confirmation de suppression. Les créneaux réservés restent protégés des
  modifications locales.
- Paiements · exemples identifiés, détails, filtres, statistiques et indication
  du statut de remboursement. Aucun paiement ou remboursement réel n’est réalisé.
- Notifications · historique local, compteur, lecture individuelle ou groupée
  et préférence e-mail locale. Aucun message n’est envoyé.
- Téléconsultations · liste et attente locales, aperçu caméra et test du micro
  avec autorisation du navigateur. L’aperçu nécessite localhost ou HTTPS.
  Le lien Jitsi existant ouvre un service externe uniquement après consentement.
  Il reste une démonstration publique et ne doit pas recevoir de données médicales réelles.

## Services HTTP préparés

Les services `rendez-vous`, `patient`, `medecin`, `specialite`,
`disponibilite`, `paiement`, `notification` et `teleconsultation`
exposent une propriété `api` basée sur HttpClient et RxJS. Aucune requête
HTTP métier n’est appelée par les écrans de gestion pendant cette phase.
Le client centralise les erreurs et prend en charge les listes simples ou
pagées. Les appels de réservation, statut et annulation sont préparés dans
`RendezVousService`.

Les contrats des patients, spécialités, paiements, absences, notifications et
vidéo restent à valider avec les services existants. Les chemins proposés pour
les modules absents de MS3 sont des emplacements de raccordement, sans garantie
qu’une API correspondante existe. Stripe, les reçus, l’envoi de courrier et le
fournisseur vidéo de production nécessitent une intégration ultérieure.

## Fichiers ajoutés

- `src/app/app.routes.ts`
- `src/app/models/mediconnect.models.ts`
- `src/app/data/demo-data.service.ts`
- `src/app/management.component.ts` et `management.component.html`
- `src/app/payment-checkout.component.ts`
- `src/app/services/api-client.service.ts` et `resource.service.ts`
- `src/app/services/rendez-vous.service.ts`, `patient.service.ts`,
  `medecin.service.ts`, `specialite.service.ts`, `disponibilite.service.ts`,
  `paiement.service.ts`, `notification.service.ts`, `teleconsultation.service.ts`
- `src/app/app.spec.ts`, `management.component.spec.ts`,
  `teleconsultation.component.spec.ts`

## Fichiers modifiés

- `src/app/app.ts`, `app.html`, `app.config.ts`
- `src/app/agenda.store.ts`, `agenda.store.spec.ts`
- `src/app/notification.store.ts`, `notification.store.spec.ts`
- `src/app/teleconsultation.component.ts`, `src/features.css`
- `package.json`, `package-lock.json`, `tsconfig.json`
- `README.md`

Le proxy Angular local pointe vers le MS3 sur le port 8083. Le mode « Connecter
MS3 » charge les médecins, les rendez-vous et les créneaux exposés par
`GET /api/doctors/{id}/slots`. Les opérations de réservation, de modification
du motif, de statut, de médecin et de créneau appellent le backend.

Le backend ne possède pas de routes patients, spécialités, paiements,
notifications ou absences. Ces écrans restent en mode démonstration et sont
signalés comme locaux dans l’interface.
