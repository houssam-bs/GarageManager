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

Apres le schema de base, executer `step7_multi_garage.sql`, puis `step7b_app_role.sql`.
Le script `step7` vide les comptes et donnees metier existants : il est volontairement destructif
car les anciens enregistrements n'ont pas de proprietaire Garage fiable. Il faut sauvegarder et
confirmer la remise a zero avant son execution. Le script `step7b` cree le role sans mot de passe :
apres son execution, remplacer le commentaire `ALTER ROLE ... PASSWORD` par une commande contenant
un secret fort et unique, l'executer dans SQL Editor, puis utiliser ce meme secret dans `db.properties`.
Ne jamais laisser un mot de passe d'exemple ni le commiter dans Git.

## Base deja existante

`CREATE TABLE IF NOT EXISTS` ne met pas a niveau les colonnes d'une ancienne table. Si une ancienne
version de `schema.sql` a deja ete executee, ne pas supposer que les scripts d'etapes vont corriger
les tables existantes. Faire une sauvegarde et verifier la structure actuelle. `step7_multi_garage.sql` est prevu pour
la remise a zero acceptee dans ce projet ; il ne doit pas etre lance si des donnees sont a conserver.

L'application Java ne lance pas `schema.sql` automatiquement au demarrage. Elle ouvre une connexion
JDBC avec les parametres de `src/main/resources/db.properties`. Les mises a jour d'authentification
qui se produisent avant `Session.login` positionnent explicitement le contexte du garage du compte
(code temporaire, echec et succes de connexion) afin de respecter la policy RLS `app_users`.

## Securite

Les politiques RLS filtrent les donnees par `app.current_garage_id`, et les cles etrangeres composites
empechent les relations entre enregistrements de garages differents. L'application refuse les connexions
JDBC avec un role `SUPERUSER` ou `BYPASSRLS`. Utiliser exclusivement le role dedie `garage_app` cree
par `step7b_app_role.sql`. Remplacer son mot de passe d'exemple avant execution et ne jamais commiter
les credentials dans Git.

**Limite de securite a connaitre :** le client JavaFX se connecte directement a PostgreSQL et connait donc
les identifiants JDBC. Un utilisateur capable d'extraire ces identifiants peut se connecter lui-meme et
modifier `app.current_garage_id`. Le filtrage RLS base sur ce parametre protege contre les erreurs
accidentelles de l'application, mais ne constitue pas une isolation forte contre un utilisateur malveillant.
Une protection forte necessiterait de garder les identifiants DB sur un serveur de confiance (API) ou
d'utiliser une authentification serveur/JWT avec des politiques RLS fondees sur une identite non falsifiable
par le client. Cette limite doit etre prise en compte dans la documentation et la demonstration.
