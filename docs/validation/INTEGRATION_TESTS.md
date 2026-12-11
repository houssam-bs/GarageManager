# Tests d'intégration PostgreSQL — GarageManager

## Objectif

`ClientDaoIntegrationTest` exerce le DAO JDBC contre un véritable serveur PostgreSQL démarré automatiquement par Testcontainers. Le conteneur utilise l'image `postgres:16-alpine` et une base `garagemanager_test` jetable.

Les scénarios vérifiés sont :

- insertion, recherche, mise à jour et suppression d'un client via `ClientDao` ;
- recherche d'un client avec le nombre de véhicules associé ;
- refus de supprimer un client encore référencé par un véhicule (contrainte de clé étrangère).

## Prérequis

- Docker Desktop installé et démarré ;
- Java 21 ;
- Maven.

## Exécution

Depuis le dossier qui contient `pom.xml` :

```bash
mvn clean test
```

Au premier lancement, Testcontainers télécharge `postgres:16-alpine` si l'image n'est pas déjà présente. Le conteneur est démarré pour les tests puis arrêté automatiquement.

## Isolation et sécurité

- Les tests ne lisent jamais `src/main/resources/db.properties` pour choisir leur serveur : les propriétés JDBC `garagemanager.db.url`, `garagemanager.db.user` et `garagemanager.db.password` sont définies en mémoire par le test et pointent vers le port aléatoire du conteneur.
- Un rôle PostgreSQL dédié `garage_test`, sans `SUPERUSER` ni `BYPASSRLS`, est créé dans le conteneur.
- Le nettoyage `TRUNCATE` est exécuté uniquement avec les identifiants administrateur du conteneur éphémère.
- Aucune URL, aucun identifiant et aucune donnée Supabase ne sont utilisés.
- Le conteneur et sa base sont supprimés à la fin du cycle de test ; ne jamais remplacer cette configuration par l'URL Supabase.

Si Docker n'est pas démarré ou si l'image ne peut pas être téléchargée, les tests d'intégration échoueront : ce n'est pas un échec de connexion à la base de production.
