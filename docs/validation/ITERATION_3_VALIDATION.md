# Checklist de validation — Itération 3

Cette checklist présente la validation technique et fonctionnelle de GarageManager. Elle complète les tests automatisés et documente les vérifications réalisées avant la livraison du projet.

**État au 10 décembre 2026 :** `mvn clean test` exécuté avec succès sous Java 25.0.4.1 (cible de compilation Java 21) : 88 tests exécutés, 0 échec, 0 erreur et 0 test ignoré. Les deux tests d'intégration PostgreSQL avec Testcontainers ont également réussi. L'application JavaFX a été lancée et les vérifications fonctionnelles présentées ci-dessous ont été réalisées avec succès.

## 1. Compilation et tests automatisés

- [x] Compilation Maven réussie.
- [x] `mvn clean test` : 88 tests, 0 échec, 0 erreur, 0 ignoré — `BUILD SUCCESS`.
- [x] `ClientDaoIntegrationTest` : 2 tests réussis avec PostgreSQL Testcontainers.
- [x] Tests unitaires des modèles, DAO, services et utilitaires réussis.
- [x] Application JavaFX lancée avec succès.

Commandes utilisées depuis le dossier contenant `pom.xml` :

```bash
mvn clean test
mvn javafx:run
```

**Résultat de la dernière exécution :**

- Tests run : 88
- Failures : 0
- Errors : 0
- Skipped : 0
- Build : SUCCESS

Pour les tests d'intégration sous Windows, Docker Desktop doit être démarré. Dans l'environnement de validation utilisé, la variable suivante a été définie dans le terminal avant Maven :

```cmd
set DOCKER_HOST=npipe:////./pipe/docker_engine
```

Les tests Testcontainers utilisent un conteneur PostgreSQL temporaire et isolé. Ils ne doivent pas utiliser la base Supabase réelle.

## 2. Vérification des menus contextuels

### Clients — Responsable

- [x] Menu contextuel visible au clic droit.
- [x] Options du menu vérifiées.
- [x] Vérification des actions Voir les véhicules, Modifier et Supprimer.

### Véhicules — Responsable

- [x] Menu contextuel visible au clic droit.
- [x] Options du menu vérifiées.
- [x] Vérification des actions disponibles.

### Réparations — Responsable et Employé

- [x] Menu contextuel visible pour les deux rôles.
- [x] Options adaptées au rôle vérifiées.
- [x] Vérification des autorisations associées à chaque profil.

Les menus contextuels ont été vérifiés pour les différents profils. Les actions disponibles dépendent des autorisations du compte connecté.

## 3. Vérifications fonctionnelles

### Recherches

- [x] Recherche des clients.
- [x] Recherche des véhicules.
- [x] Recherche des réparations.

### Gestion des rôles et permissions

- [x] Vérification de l'accès Employé.
- [x] Vérification de l'affichage des réparations affectées à l'employé.
- [x] Vérification des restrictions : l'employé peut modifier uniquement le statut et le diagnostic de ses réparations affectées.
- [x] Vérification des actions réservées au Responsable.

### Dashboard

- [x] Vérification de l'affichage du Dashboard.
- [x] Vérification des indicateurs et des données affichées.

### Notifications

- [x] Vérification de l'affichage des notifications.
- [x] Vérification des notifications liées aux changements de statut et de diagnostic.

### Finances

- [x] Vérification des filtres financiers.
- [x] Génération du rapport financier.
- [x] Export CSV des données financières.
- [x] Ouverture et vérification du fichier CSV dans Excel.
- [x] Vérification de l'affichage correct des accents et de la séparation des colonnes.

**Exemple de résultat vérifié dans le rapport financier :**

- Revenus : 17 240
- Dépenses : 5 500
- Résultat net : 11 740

### Multi-Garage

- [x] Vérification fonctionnelle avec deux comptes de garages indépendants.
- [x] Vérification de l'accès de chaque compte à ses propres données.
- [x] Vérification de l'isolation des données entre les deux garages.

## 4. Revue technique complémentaire

- [x] Vérification des plans SQL `EXPLAIN (ANALYZE, BUFFERS)` pour Repairs, Notifications, Payments, Expenses et Clients.
- [x] Mise à jour des statistiques PostgreSQL avec `ANALYZE` sur les cinq tables.
- [x] Revue des transactions Stock, Factures, Paiements, Affectations et création du premier Responsable.
- [x] Renforcement du rollback afin de conserver l'exception d'origine si le rollback échoue.
- [x] Contrôle DAO des identifiants et quantités positifs pour les mouvements de pièces.
- [x] Messages d'erreur inattendue masquant les détails JDBC à l'utilisateur et journalisation côté application.
- [x] Gestion explicite du rejet d'une tâche asynchrone et limitation de la file d'attente.

## 5. Preuves de validation

- [x] Résultat Maven final : 88 tests, 0 échec, 0 erreur et 0 test ignoré.
- [x] Vérification des menus contextuels des différents rôles.
- [x] Vérification fonctionnelle des recherches.
- [x] Vérification des permissions Employé et Responsable.
- [x] Vérification du Dashboard.
- [x] Vérification des notifications.
- [x] Vérification des filtres et du rapport financier.
- [x] Vérification de l'export CSV dans Excel.
- [x] Vérification fonctionnelle des scénarios multi-garage.

Ne pas inclure `db.properties`, les mots de passe, le dump PostgreSQL ou des données personnelles réelles dans les captures ou l'archive.

## 6. Précautions avant livraison

- Ne pas relancer les scripts SQL de migration déjà exécutés, notamment `step7_multi_garage.sql`.
- Ne pas exécuter de tests destructifs sur la base Supabase réelle.
- Vérifier que les fichiers de configuration contenant des identifiants restent exclus de l'archive et du dépôt Git.
- Conserver uniquement les scripts SQL, ressources, documents et fichiers nécessaires au fonctionnement et à la remise du projet.

## 7. Conclusion

La validation technique et fonctionnelle de l'itération 3 a été réalisée avec succès sur l'environnement Windows utilisé pour le projet.

Les 88 tests automatisés, y compris les deux tests d'intégration PostgreSQL avec Testcontainers, ont réussi. L'application JavaFX démarre correctement et les vérifications fonctionnelles des modules, des rôles, du Dashboard, des notifications, des finances et de l'isolation multi-garage ont été effectuées avec succès.

L'ensemble des points prévus dans cette checklist est validé.