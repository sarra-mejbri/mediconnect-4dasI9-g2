# Envoi direct des notifications en local

Le formulaire Notifications envoie le message au service local, qui le transmet à Resend. Aucun logiciel de messagerie ne s’ouvre. Le backend MS3 reste inchangé.

## Configuration

1. Créez un compte sur [Resend](https://resend.com/).
2. Copiez `.env.mail.example` vers `.env.mail.local` dans `Frontend/ms3-rendez-vous`.
3. Renseignez `RESEND_API_KEY` avec votre clé API Resend. Le modèle utilise l’expéditeur d’essai `onboarding@resend.dev`.
4. Dans le terminal de ce dossier, lancez `npm start`. Si l’application tourne déjà, arrêtez-la puis relancez-la.
5. Ouvrez [Notifications](http://localhost:4303/notifications), saisissez votre adresse et cliquez sur « Envoyer le message ».

Avec `onboarding@resend.dev`, Resend limite l’envoi à l’adresse du compte Resend. Pour tester vers `rawenaaouina@gmail.com`, utilisez ce compte Gmail comme adresse de votre compte Resend. L’envoi à d’autres destinataires, dont une adresse `@esprit.tn`, demande un domaine d’expédition vérifié dans Resend. Consultez [la documentation Resend](https://resend.com/docs/api-reference/emails/send-email).

Le fichier local contient la clé et est exclu de Git. Ne la partagez pas. Une réponse positive indique que le prestataire a accepté le message. Vérifiez aussi les courriers indésirables et les événements dans Resend.

Le service fourni est destiné au développement local. Un déploiement public exige un service d’envoi adapté à l’application et une gestion des accès. Les adresses enregistrées dans les fiches de démonstration restent dans la session.

## Vérification sans envoi réel

`npm run test:mail` utilise un prestataire simulé.
