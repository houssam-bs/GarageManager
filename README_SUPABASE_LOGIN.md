# Connexion GarageManager — version actuelle

Cette version authentifie les comptes de l'application depuis la table PostgreSQL `public.app_users` avec l'email et le mot de passe (ou un code temporaire au premier accès). Elle n'utilise pas Supabase Auth ni `public.profiles`.

## Création du premier Responsable

Si la base ne contient aucun Responsable actif, l'écran de connexion propose de créer le compte Responsable (nom, email et mot de passe), même si des comptes Employé existent déjà. Ensuite, un Responsable peut créer les comptes dans **Utilisateurs**.

Un compte créé avec un code temporaire doit choisir le rôle associé, saisir son email et le code, puis définir son mot de passe personnel.

## Configuration de la base

Copiez `src/main/resources/db.properties.example` vers `src/main/resources/db.properties` et renseignez les paramètres JDBC PostgreSQL (`db.url`, `db.user` et `db.password`). Le vrai fichier est ignoré par Git ; ne le publiez jamais.

L'application desktop se connecte directement à PostgreSQL avec les identifiants configurés. Ne distribuez pas une version contenant un mot de passe PostgreSQL partagé à des utilisateurs finaux ; préférez une API ou un backend sécurisé.