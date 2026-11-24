# GarageManager — scripts PostgreSQL

Les DAO Java utilisent le schema final de la base : `clients`, `vehicles`, `repairs`, `app_users`,
`repair_assignments`, `notifications`, `parts`, `repair_parts`, `invoices`, `invoice_parts`,
`payments` et `expenses`.

## Nouvelle installation

Deux possibilites :

- **Schema complet** : executer une seule fois `src/main/resources/schema.sql` dans Supabase SQL Editor.
- **Installation par etapes** : executer dans cet ordre les scripts ci-dessous.

  1. `step2_clients_vehicles.sql`
  2. `step3_repairs.sql`
  3. `step4_parts.sql`
  4. `step4b_users_assignments_notifications.sql`
  5. `step5_invoices.sql`
  6. `step6_finances.sql`

Ne pas executer le schema complet puis les scripts d'etapes sans raison : les deux chemins servent
au meme objectif, a savoir creer le schema final.

## Base deja existante

`CREATE TABLE IF NOT EXISTS` ne met pas a niveau les colonnes d'une ancienne table. Si une ancienne
version de `schema.sql` a deja ete executee, ne pas supposer que les scripts d'etapes vont corriger
les tables existantes. Faire une sauvegarde, verifier la structure actuelle et appliquer une migration
`ALTER TABLE` adaptee avant de relancer l'application.

L'application Java ne lance pas `schema.sql` automatiquement au demarrage. Elle ouvre une connexion
JDBC avec les parametres de `src/main/resources/db.properties`.

## Securite

Les scripts activent RLS sur les tables applicatives. Ne jamais ajouter de credentials dans les scripts
SQL ou dans Git. Le compte PostgreSQL utilise par JDBC doit avoir les droits necessaires aux operations
de l'application.
