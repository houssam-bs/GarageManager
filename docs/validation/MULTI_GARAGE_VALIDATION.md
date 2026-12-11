# Validation manuelle — Multi-Garage

Ce document présente les vérifications fonctionnelles réalisées sur le fonctionnement Multi-Garage de GarageManager, ainsi que les précautions techniques à respecter avant toute nouvelle installation.

## 1. Précautions avant toute modification de Supabase

- Conserver une copie du dump PostgreSQL hors du dossier du projet.
- Ne jamais publier `db.properties`, le mot de passe PostgreSQL ou le dump.
- Vérifier que le dump est lisible avec `pg_restore --list "CHEMIN_VERS_LE_DUMP.dump"`.
- Le fait que l'archive soit listable ne remplace pas un test de restauration.
- `database/sql/step7_multi_garage.sql` est destructif : il supprime les comptes et données applicatives existants. Ne l'exécuter que si la remise à zéro des données de test est explicitement voulue et qu'une sauvegarde a été vérifiée.

## 2. Configuration SQL

La configuration Multi-Garage repose sur les scripts SQL prévus dans le projet :

- `src/main/resources/schema.sql` : schéma de base.
- `database/sql/step7_multi_garage.sql` : mise en place de la structure Multi-Garage.
- `database/sql/step7b_app_role.sql` : configuration du rôle applicatif.

Ces scripts correspondent à des étapes d'installation. Ils ne doivent pas être relancés sur une base déjà configurée sans vérifier leur contenu et leurs effets.

Le rôle applicatif `garage_app` doit utiliser un mot de passe long et unique. Les paramètres de connexion sont conservés localement dans `src/main/resources/db.properties`, qui ne doit jamais être ajouté à Git.

## 3. Vérification fonctionnelle réalisée

### A. Deux garages indépendants

- [x] Création et utilisation de deux comptes de garages indépendants.
- [x] Connexion avec les deux comptes.
- [x] Vérification du fonctionnement de l'application avec chaque compte.
- [x] Vérification de la séparation des données entre les deux garages.

### B. Fonctionnement général

- [x] Vérification du fonctionnement des modules avec les comptes de test.
- [x] Vérification de l'accès aux fonctionnalités selon le compte connecté.

Les vérifications ont été réalisées dans l'application JavaFX avec deux comptes de garages distincts.

## 4. Scénarios complémentaires de référence

Les scénarios suivants constituent des contrôles complémentaires à conserver pour les futures évolutions ou les nouvelles installations :

- Vérifier l'unicité des plaques d'immatriculation et des références de pièces à l'intérieur d'un même garage.
- Vérifier qu'une même plaque ou référence peut être utilisée dans deux garages différents si les règles métier le permettent.
- Vérifier la création d'un compte Employé avec un code temporaire et son activation.
- Vérifier le verrouillage après plusieurs tentatives d'authentification incorrectes.
- Vérifier le refus de connexion d'un compte désactivé.
- Vérifier les relations entre clients, véhicules, réparations, employés et garages différents.
- Vérifier que les statistiques et rapports du Dashboard concernent uniquement le garage connecté.

Ces scénarios complémentaires ne sont pas tous déclarés comme tests réalisés dans le cadre de cette validation.

## 5. Limites de sécurité

Le client JavaFX se connecte directement à PostgreSQL. Un utilisateur ayant accès aux identifiants JDBC peut potentiellement les extraire et modifier le paramètre `app.current_garage_id`.

Les politiques RLS et les clés étrangères composites réduisent les erreurs et les mélanges accidentels, mais ne constituent pas une isolation forte contre un utilisateur malveillant disposant des identifiants de connexion.

Une isolation forte nécessite un serveur de confiance ou une authentification serveur/JWT avec une identité qui ne peut pas être falsifiée par le client.

## 6. Conclusion

Les vérifications fonctionnelles Multi-Garage réalisées avec deux comptes indépendants ont été concluantes dans l'environnement de test utilisé.

La séparation des données entre les deux garages a été vérifiée. Les scénarios complémentaires et les limites de sécurité sont documentés afin de faciliter les futures validations et évolutions du projet.