# Paiement Stripe dans MediConnect

Cette intégration frontend utilise les liens Payment Links hébergés par Stripe. Elle ne demande et ne stocke aucune clé API secrète, et ne modifie pas MS3.

## Activer les paiements réels

1. Dans le Dashboard Stripe, basculez vers le compte de production et terminez la vérification de l’entreprise et du compte bancaire.
2. Créez un produit « Consultation MediConnect » et un prix ponctuel fixe dans le catalogue.
3. Créez un lien de paiement en production pour ce prix et copiez son URL `https://buy.stripe.com/...`.
4. Ajoutez une entrée dans `public/stripe-payment-links.json` :

```json
{
  "paymentLinks": [
    {
      "label": "Consultation · 25 EUR",
      "amount": 25,
      "currency": "EUR",
      "url": "https://buy.stripe.com/REMPLACER_PAR_VOTRE_LIEN"
    }
  ]
}
```

Ajoutez une entrée par tarif réellement créé dans Stripe. Le montant et la devise affichés dans le formulaire proviennent de cette configuration; le montant ne peut donc pas être changé séparément du lien utilisé. L’application accepte seulement les URL HTTPS du domaine `buy.stripe.com`.

Pour utiliser le lien sans modifier le JSON, choisissez « Carte en ligne · Stripe », collez le lien de production dans le champ du formulaire, sélectionnez un rendez-vous puis cliquez sur « Ouvrir le lien Stripe ». Le lien est gardé dans le stockage local du navigateur. Le raccourci « Créer ou retrouver un lien dans Stripe » ouvre les Payment Links de production.

Le convertisseur fonctionne dans les deux sens entre DT et EUR, USD ou les devises présentes dans les liens configurés. Il récupère les taux quotidiens depuis ExchangeRate-API, les met en cache localement jusqu’à leur prochaine mise à jour et affiche leur date. Ce taux indicatif ne fixe pas le tarif Stripe et peut différer du taux appliqué par une banque.

## Limites sans backend

- Stripe encaisse via sa page hébergée, mais MS3 ne reçoit pas le résultat et la liste MediConnect ne peut pas confirmer ou rapprocher la transaction.
- Le retour du client depuis Stripe ne prouve pas qu’un paiement a réussi. Ne marquez pas un rendez-vous comme payé sur la seule base d’une redirection navigateur.
- Les montants sont des liens à prix fixe. Générer un tarif par rendez-vous, vérifier le statut, traiter les webhooks et mettre à jour le rendez-vous exigent un endpoint serveur sécurisé.
- Les options « Espèces au cabinet » et « Carte au cabinet » restent des brouillons locaux, comme auparavant; elles ne débitent aucune carte.

## Sécurité et disponibilité

Ne mettez jamais `sk_...`, `rk_...` ou un secret de signature webhook dans Angular, dans `public/` ou dans le navigateur. Stripe réserve la clé secrète aux requêtes côté serveur.

Stripe ne liste actuellement pas la Tunisie parmi ses pays/régions pris en charge pour l’ouverture d’un compte de paiement, et TND ne figure pas dans sa liste des devises de présentation prises en charge. Si l’entreprise est enregistrée ailleurs, vérifiez son admissibilité et les devises permises pour ce compte avant de créer les liens. N’utilisez que des informations d’entreprise et bancaires exactes.
