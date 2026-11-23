# GarageManager — dossier de remise Iteration 2

## Périmètre

Cette archive contient le projet JavaFX/Maven, l'organisation MVC, les vues FXML, les couches Model/Controller/DAO/Service, la connexion PostgreSQL, les scripts SQL, la documentation technique et les sources de tests JUnit présentes dans cette version. Certaines fonctionnalités dépassent le périmètre initial de l'Iteration 2 ; elles sont conservées car elles font partie de la même application.

## Configuration

1. Installer JDK 21 et Maven.
2. Copier `src/main/resources/db.properties.example` vers `src/main/resources/db.properties`.
3. Renseigner `db.url`, `db.user` et `db.password` avec les paramètres de la base PostgreSQL.
4. Pour une nouvelle base, exécuter une seule fois `src/main/resources/schema.sql` dans Supabase SQL Editor ou via `psql`. Il est également possible d'utiliser les scripts progressifs décrits dans `database/sql/README.md`, mais il ne faut pas mélanger les deux méthodes.
5. Depuis la racine du projet, lancer `mvn clean javafx:run`.
6. Pour exécuter les tests : `mvn clean test`.

Le fichier `db.properties` contenant les identifiants réels est ignoré par Git et ne doit jamais être partagé ni commité. Le schéma SQL n'est pas exécuté automatiquement par l'application.

## Documents UML et MLD à ajouter manuellement

Les versions corrigées du diagramme de classes et du MLD sont à ajouter manuellement par le groupe avant la remise finale, dans les emplacements suivants :

- Diagramme de classes : `docs/uml/diagramme-classes/`
- MLD : `database/conception/`

L'ancienne image du diagramme de classes et l'ancien PDF MLD ne sont pas inclus dans cette archive afin d'éviter de conserver des versions obsolètes. Le diagramme de cas d'utilisation, le cahier des charges, le document des exigences et les autres documents de conception restent inclus.

## Éléments à compléter par le groupe

- Ajouter les versions corrigées du MLD et du diagramme de classes dans les emplacements indiqués.
- Ajouter le lien GitHub du dépôt correspondant à cette version.
- Joindre les rapports individuels et le rapport général demandés par l'enseignant.
- Exécuter `mvn clean test` dans l'environnement final du groupe et consigner le résultat réellement obtenu.

## Sécurité

Ne jamais publier les identifiants PostgreSQL, mots de passe ou codes temporaires. Les paramètres réels restent dans le fichier local `src/main/resources/db.properties`, exclu du dépôt Git.
