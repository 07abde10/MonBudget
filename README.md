# MonBudget

Application Android pour suivre ses dépenses, respecter un budget et garder les justificatifs au même endroit.

Java + XML, SQLite.

## Écrans

- Accueil : total du mois, budget, reste par jour, semaine, dépenses récentes
- Nouvelle dépense / Modifier : montant, catégorie, marchand, date, paiement, photo du reçu
- Dépenses : recherche, statistiques par catégorie, modifier, supprimer
- Budgets : budget mensuel et par catégorie, alertes
- Reçus : photos des justificatifs, recherche, badge « Non lié »
- Statistiques : tableau du mois et conversion en EUR / USD (API REST)
- Thème : Clair, Sombre, Chaleureux

## Fonctions Android utilisées

SQLite, ListView + ArrayAdapter, Intents explicites et implicites (appareil photo, galerie),
notifications + BroadcastReceiver, thread secondaire + ProgressBar, API REST + JSON,
permissions à l'exécution (caméra, notifications).
