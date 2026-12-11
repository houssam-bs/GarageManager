# GarageManager

Application desktop Java 21 / JavaFX / Maven, base PostgreSQL hébergée sur Supabase.

## Prérequis

- JDK 21 installé et configuré (`java -version`).
- Maven installé et accessible depuis le terminal (`mvn -version`).
- Une base PostgreSQL accessible (Supabase ou PostgreSQL local).

## Architecture MVC

- **Model** : `src/main/java/com/garagemanager/model`
- **View** : `src/main/java/com/garagemanager/view/Navigator.java` charge les vues FXML de `src/main/resources/fxml`; le thème est dans `src/main/resources/css`.
- **Controller** : `src/main/java/com/garagemanager/controller` traite les événements des vues.
- **Accès aux données** : `dao` et `database`; les règles métier sont dans `service`.

## Lancer

1. Supabase > SQL Editor : créer le schéma avec `src/main/resources/schema.sql` (ou suivre les étapes 2 à 6 de `database/sql/README.md`).
2. Exécuter `database/sql/step7_multi_garage.sql` pour activer l'isolation par Garage. **Ce script vide les comptes et données existants** : sauvegarder la base et ne l'exécuter que si la remise à zéro est voulue.
3. Exécuter `database/sql/step7b_app_role.sql`, puis définir manuellement un mot de passe fort avec `ALTER ROLE garage_app WITH PASSWORD '...';` dans SQL Editor.
4. Copier `src/main/resources/db.properties.example` vers `src/main/resources/db.properties`, puis renseigner l'URL JDBC, `db.user=garage_app` et le mot de passe du rôle applicatif. Le fichier `db.properties` est ignoré par Git.
5. Depuis la racine du projet, compiler et lancer avec `mvn clean javafx:run`.
6. Depuis l’écran de connexion, **Créer un compte Responsable** crée un Garage indépendant et son Responsable. Celui-ci peut créer ses Employés depuis **Utilisateurs**.

La structure SQL complète est documentée dans `database/sql/README.md`. Les scripts SQL sont manuels : ils ne sont jamais exécutés automatiquement par l’application. Le compte JDBC `garage_app` doit rester sans `SUPERUSER` ni `BYPASSRLS`.

Tests automatisés : `mvn clean test` (88 tests réussis, aucune erreur). Docker Desktop doit être démarré pour les tests d’intégration PostgreSQL Testcontainers ; ils créent une base jetable isolée et ne se connectent jamais à Supabase. Le plan de vérification manuelle Multi-Garage (deux garages, codes temporaires, relations et authentification) est dans `docs/validation/MULTI_GARAGE_VALIDATION.md`.

## Étape 2 : Clients et Véhicules

- Clients : liste, recherche (nom, téléphone, email), ajout, modification (double-clic), suppression.
- Véhicules : liste, recherche (plaque, marque, modèle, propriétaire), ajout, modification, suppression.
- Bouton « Véhicules » sur un client : ouvre la liste filtrée sur ce client.
- Règles : plaque unique (normalisée en majuscules), un véhicule a toujours un propriétaire, un client avec des véhicules ne peut pas être supprimé.
- Les opérations de création et de modification des clients et véhicules sont réservées au Responsable. L'Employé ne dispose pas des droits sur ces modules.

## Étape 3 : Réparations

1. Dans Supabase > SQL Editor, exécuter `database/sql/step3_repairs.sql`.
2. Relancer le projet avec `mvn clean javafx:run`.
3. Ouvrir **Réparations** dans la barre de navigation.

Fonctionnalités : tableau Kanban à six statuts, recherche, création/modification d'une réparation, changement de statut, diagnostic et historique des réparations par véhicule.

Le statut `LIVREE` renseigne automatiquement la date de livraison. Les autres statuts effacent cette date afin de garder une donnée cohérente.

## Étape 4 : Pièces de rechange et stock

1. Dans Supabase > SQL Editor, exécuter `database/sql/step4_parts.sql` (après l'étape 3 ; sans danger si déjà exécuté).
2. Relancer avec `mvn clean javafx:run`, puis ouvrir **Pièces**.

Fonctionnalités :

- Écran Pièces : cartes (références en stock, pièces sous le seuil, valeur du stock), recherche (référence, nom, catégorie), filtre par catégorie, filtre « Stock bas », ajout et modification (double-clic).
- États : **Stock bas** (quantité nulle ou inférieure au seuil), **Au seuil** (quantité = seuil), **OK**. L'onglet Pièces affiche « Pièces (N) » en rouge tant que N références ont atteint leur seuil.
- Réparations > bouton **Pièces utilisées** : ajouter une pièce, changer sa quantité (− / +) ou la retirer. Chaque action met le stock à jour dans la même transaction SQL ; le stock ne peut jamais devenir négatif (« Stock insuffisant »). Retirer une pièce la remet en stock.
- Le prix de la pièce est figé sur la ligne au moment de l'ajout (base des futures factures).
- Une réparation **Livrée** est verrouillée : ses pièces ne sont plus modifiables.

## Mise à jour du cahier des charges (novembre 2026)

1. Dans Supabase > SQL Editor, exécuter `database/sql/step4b_users_assignments_notifications.sql` (après les étapes 3 et 4 ; sans danger si déjà exécuté).
2. Relancer avec `mvn clean javafx:run`. Au premier lancement, créer le compte Responsable. Les anciens comptes Supabase Auth ne sont plus utilisés : la connexion passe par la table `app_users`.

**Comptes et sécurité (section 6)**

- Le Responsable crée un compte Employé dans **Utilisateurs** ; l'application génère un code temporaire (ex. `K7QM-4TXD`), valable 48 h et à usage unique, affiché une seule fois.
- À sa première connexion, l'employé saisit ce code puis choisit son mot de passe personnel.
- Mots de passe et codes temporaires sont hachés (BCrypt), jamais stockés en clair ; 5 échecs verrouillent le compte 5 minutes.
- Le Responsable crée, modifie et désactive les comptes, et peut générer un nouveau code (mot de passe oublié). Il reste toujours au moins un Responsable actif.

**Droits (section 4)**

| | Responsable | Employé |
|---|---|---|
| Clients, véhicules, pièces, factures, finances, utilisateurs | oui | non |
| Réparations | toutes : création, modification, affectation | seulement celles qui lui sont affectées : statut et diagnostic |
| Pièces utilisées | ajout / retrait (met le stock à jour) | consultation seule |
| Historique d'un véhicule | complet | limité aux réparations auxquelles il participe |

Les droits sont vérifiés dans la couche service (pas seulement masqués dans l'écran). Les opérations de gestion des clients et des véhicules sont réservées au Responsable.

**Affectation et notifications (section 5)**

- Réparations > **Affecter des employés** : un ou plusieurs employés par réparation, un employé peut avoir plusieurs réparations. Chaque affectation est enregistrée (qui l'a faite, quand).
- Cloche : l'employé est notifié quand une réparation lui est affectée ; le Responsable est notifié quand un employé change le statut ou le diagnostic. Chaque notification indique l'auteur, la date, le type de changement et son état (lue / non lue). La pastille est rafraîchie toutes les 30 secondes.

## Étape 5 : Factures et paiements

1. Dans Supabase > SQL Editor, exécuter `database/sql/step5_invoices.sql` (après les étapes 3, 4 et 4b ; sans danger si déjà exécuté).
2. Relancer avec `mvn clean javafx:run`, puis ouvrir **Factures** (Responsable uniquement).

Fonctionnement :

- **Nouvelle facture** : choisir une réparation *Terminée* ou *Livrée* sans facture, saisir la main-d'œuvre (et sa description). Les pièces utilisées sont copiées et figées sur la facture. Numéro automatique `F-2026-0001`. Une réparation ne peut avoir qu'une facture ; une fois facturée, ses pièces ne sont plus modifiables.
- **Total = main-d'œuvre + pièces**, toujours recalculé. **État calculé** à partir des paiements : *Non payée* (rien payé), *Partiellement payée*, *Payée* (total atteint). Il n'est jamais saisi à la main.
- **Enregistrer un paiement** : total ou partiel, mode (espèces, carte, virement, chèque), date. Le montant ne peut pas dépasser le reste à payer (vérifié dans une transaction : deux paiements simultanés ne peuvent pas sur-payer).
- Les paiements sont la **source des revenus** (étape 6) : aucun revenu n'est saisi une 2e fois.
- Filtres : recherche (n°, client, plaque, dossier), client, période (ce mois, mois dernier, cette année), état.
- **Imprimer** : ouvre la boîte d'impression du système (imprimante ou « Microsoft Print to PDF »).

## Étape 6 — Finances

1. Exécuter `database/sql/step6_finances.sql` dans le SQL Editor de Supabase (table `expenses`).
2. Menu **Finances** (Responsable uniquement) : période (presets ou deux dates), cartes Revenus / Dépenses / Résultat, graphique par mois (vert = revenus, gris = dépenses), opérations récentes, bouton **Ajouter une dépense**.
3. Les **revenus sont les paiements** des factures (jamais saisis deux fois) ; les dépenses sont saisies ici et peuvent être supprimées.
4. Tests : `FinanceCalcTest`, `FinanceServiceTest`.

## Documentation du projet

Les documents de conception ont été mis à jour pour refléter l'architecture et la structure de données de l'Itération 2.

- **MLD de référence (Itération 2)** : `database/conception/GarageManager_MLD_Iteration2_Corrige.pdf`
- **Diagramme de classes de référence (Itération 2)** : `docs/uml/diagramme-classes/GarageManager_Class_Diagram_Iteration2.png`

Les versions précédentes sont conservées dans le dépôt comme historique des documents de conception de l'Itération 1.

## Itération 3 — améliorations de l'interface

- Des menus contextuels (clic droit) sont disponibles sur les lignes des écrans **Clients** et **Véhicules**. Ils donnent accès aux actions pertinentes de la ligne sélectionnée ; la suppression reste réservée au Responsable.
- Les cartes de l'écran **Réparations** disposent également d'un menu contextuel. Le Responsable accède aux détails et à l'affectation ; l'Employé accède au diagnostic. Les actions Pièces utilisées et Historique restent accessibles selon les mêmes règles que les boutons visibles dans la carte.
- Les boutons existants et le double-clic de modification sont conservés : le menu contextuel est un raccourci supplémentaire, pas un remplacement des interactions déjà présentes.
- Les écrans Finances et Tableau de bord fournissent déjà des indicateurs et une visualisation des données ; les recherches et filtres existants sont décrits dans les sections fonctionnelles ci-dessus.