# Revue technique complémentaire — GarageManager

Date : 9 décembre 2026

## Périmètre vérifié

Revue statique des couches `database`, `dao`, `service` et `util`, avec une attention particulière aux connexions JDBC, transactions, erreurs, traitements asynchrones et mouvements de stock.

## Corrections appliquées

1. **Configuration JDBC** — le chargement de `db.properties` est maintenant effectué à la première demande de connexion. Un fichier absent ou incomplet produit une `SQLException` avec un état de connexion, au lieu d'un `ExceptionInInitializerError` qui échappait au `catch (Exception)` du démarrage.
2. **Démarrage** — l'échec de connexion est journalisé et l'utilisateur reçoit une instruction générale sans détails JDBC.
3. **Erreurs UI** — les `BusinessException` conservent leur message métier. Les erreurs inattendues sont journalisées avec leur stack trace et remplacées par un message utilisateur générique.
4. **Asynchronisme** — le pool JDBC conserve quatre workers et possède maintenant une file d'attente bornée à 64 tâches. Le rejet d'une tâche est transmis au callback d'erreur sur le thread JavaFX.
5. **Transactions** — un helper commun conserve l'exception initiale et ajoute une éventuelle erreur de `rollback` comme exception supprimée. Il est utilisé pour les transactions de pièces, affectations, factures/paiements et création du premier Responsable.
6. **Stock** — `RepairPartDao` refuse directement les identifiants non positifs et les quantités nulles/négatives, même si une méthode DAO est appelée sans passer par le Service.
7. **Tests** — deux tests unitaires vérifient le helper de rollback. Des tests d’intégration PostgreSQL avec Testcontainers couvrent également le CRUD réel de `ClientDao`, la recherche, le comptage des véhicules et la contrainte de clé étrangère. Ces tests utilisent un conteneur jetable et un rôle SQL non-superutilisateur.

## Vérifications SQL réalisées sur Supabase

Des plans `EXPLAIN (ANALYZE, BUFFERS)` ont été fournis et examinés pour les tables suivantes :

| Table           | Plan observé                                           |          Temps observé | Limite de l'échantillon                      |
| --------------- | ------------------------------------------------------ | ---------------------: | -------------------------------------------- |
| `repairs`       | `Index Scan` avec `idx_repairs_garage_date`            |               0,136 ms | 1 ligne retournée                            |
| `notifications` | `Index Scan` avec `idx_notifications_garage_recipient` |               2,291 ms | 2 lignes puis 0 ligne avec `read_at IS NULL` |
| `payments`      | `Index Scan Backward` avec `idx_payments_garage_date`  |               0,111 ms | 0 ligne retournée et table vide              |
| `expenses`      | `Index Scan Backward` avec `idx_expenses_garage_date`  |               0,099 ms | 0 ligne retournée et table vide              |
| `clients`       | `Seq Scan` pour `LIKE '%a%'` et `LIKE 'a%'`            | 0,145 ms puis 0,121 ms | 2 lignes seulement                           |

Les statistiques de ces cinq tables ont ensuite été mises à jour avec `ANALYZE`. Le plan Clients est cohérent avec une table de deux lignes ; il ne démontre pas un défaut de l'index `idx_clients_name`. Aucun index supplémentaire n'a été créé.

## Limites et validation avant remise

- La revue statique couvre les couches `database`, `dao`, `service` et `util`. Elle ne remplace pas une validation fonctionnelle exhaustive de chaque scénario métier.
- Le 10 décembre 2026, la commande `mvn clean test` a été exécutée avec succès sous Windows avec Java 25.0.4.1 (cible de compilation Java 21).
- Résultat : **88 tests exécutés, 0 échec, 0 erreur et 0 test ignoré (`BUILD SUCCESS`)**.
- Les tests d'intégration PostgreSQL `ClientDaoIntegrationTest` ont également réussi : 2 tests, 0 échec et 0 erreur, avec PostgreSQL Testcontainers.
- L'application JavaFX a été lancée avec succès.
- Les vérifications fonctionnelles ont couvert les recherches, les permissions Employé, les menus contextuels, le Dashboard, les notifications, les filtres financiers, le rapport financier et l'export CSV.
- L'export CSV a été ouvert et vérifié dans Excel, notamment l'affichage des accents et la séparation des colonnes.
- Le fonctionnement Multi-Garage a été vérifié avec deux comptes de garages indépendants. La séparation des données entre les deux comptes a été contrôlée.
- Les scénarios complémentaires et les limites de sécurité sont documentés dans `MULTI_GARAGE_VALIDATION.md`.
- Les vérifications SQL et les tests automatisés ne prouvent pas à eux seuls une isolation forte contre un utilisateur malveillant disposant des identifiants JDBC.
- Ne pas relancer les scripts de migration SQL, notamment `step7_multi_garage.sql`, sur une base contenant des données à conserver.
- Avant la remise, vérifier l'absence des fichiers de configuration contenant des identifiants, des dumps et des données personnelles dans l'archive et dans GitHub.
