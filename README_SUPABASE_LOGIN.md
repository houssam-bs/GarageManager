# Connexion GarageManager — comptes et multi-garage

GarageManager authentifie les comptes depuis `public.app_users` (email + mot de passe BCrypt ou code temporaire). Chaque Responsable possède son propre Garage. Les Employés créés par ce Responsable et les données métier qu'ils saisissent sont rattachés au même `garage_id`.

## Migration Supabase obligatoire

1. Faites une sauvegarde de la base.
2. Depuis Supabase SQL Editor, vérifiez que le schéma de base `src/main/resources/schema.sql` est déjà installé.
3. Exécutez `database/sql/step7_multi_garage.sql`.
4. Exécutez `database/sql/step7b_app_role.sql` après avoir remplacé le mot de passe d'exemple par un secret fort.
5. Dans `src/main/resources/db.properties`, configurez `db.user=garage_app` et le mot de passe correspondant.
6. Relancez l'application et créez le premier Responsable. Son Garage sera créé automatiquement.

**Attention : `step7_multi_garage.sql` est une migration destructive.** Elle vide les comptes et données de test existants, car on ne peut pas attribuer automatiquement les anciennes données à un Garage sans connaître leur propriétaire. Ne l'exécutez jamais sur une base contenant des données à conserver sans sauvegarde et validation.

## Sécurité RLS

L'application définit le contexte PostgreSQL `app.current_garage_id` à chaque connexion JDBC. Les politiques RLS filtrent les lignes du Garage courant. Le compte JDBC doit être un rôle dédié sans `SUPERUSER` ni `BYPASSRLS` : l'application refuse volontairement de démarrer avec `postgres` ou `service_role`, car ces rôles peuvent contourner RLS.

Ne distribuez pas le mot de passe JDBC partagé à des utilisateurs finaux. Pour un déploiement public, il faudra déplacer l'accès à la base derrière un backend/API sécurisé.

## Comptes

- La création d'un Responsable crée atomiquement un Garage puis son compte Responsable.
- La création d'un Employé se fait depuis le Responsable connecté et rattache automatiquement le compte à son Garage.
- Les comptes d'un Garage ne peuvent consulter que les données de ce Garage via les politiques RLS.
- Les emails restent uniques dans l'ensemble de l'application.
