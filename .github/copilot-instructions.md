# Projet DentalSoft V1.0 (EMSI 4IIR11) : règles pour Copilot

## Stack imposée
- Java 17+, Swing, Maven, JDBC, MySQL 8 (InnoDB, utf8mb4), JUnit 5. Mockito et Lombok facultatifs (Lombok avec modération).
- INTERDIT : Spring, Spring Boot, Hibernate, JPA ou tout ORM / framework applicatif. Aucune application web ni API REST.

## Architecture (package racine ma.dentalsoft)
- domain : entités (BaseEntity et filles), énumérations
- repository/api : interfaces ; repository/impl/jdbc_mysql : implémentations JDBC
- service/api et service/impl : règles métier, droits, transactions
- security : session, permissions, hachage
- dto, exception
- ui/view : écrans Swing (JFrame, JPanel, JDialog) ; ui/controller : contrôleurs ; ui/components : composants partagés
- Flux : vue Swing -> contrôleur -> service -> DAO JDBC -> MySQL.

## Règles de code
- AUCUN SQL dans les classes ui. SQL uniquement dans les DAO, avec PreparedStatement.
- Mapping ResultSet -> objet fait à la main.
- Transactions : setAutoCommit(false), commit, rollback, une seule connexion pour les opérations multi-tables.
- Tout appel JDBC depuis l'interface passe par un SwingWorker (jamais sur l'EDT). Désactiver les composants pendant l'opération, les réactiver dans done().
- JTable alimentée par un TableModel. Layouts : BorderLayout, CardLayout, GridBagLayout (pas de positions absolues).
- Les droits sont vérifiés dans les SERVICES (le masquage d'un bouton ne suffit pas).
- Mots de passe : BCrypt uniquement, jamais en clair (code, base, logs, scripts).
- Aucun secret dans le dépôt : paramètres MySQL dans application.properties (hors dépôt) + application.properties.example.
- Message d'erreur de connexion toujours générique. Logs techniques sans données sensibles.
- Si MySQL est indisponible : avertir, proposer « Réessayer », ne rien enregistrer partiellement.

## Interface
- Tout en français. Dates jj/mm/aaaa. Montants au format 1 250,00 DH.
- Palette : primaire #1F4E79, secondaire #14B8A6, tertiaire #64748B, fond #F6F8FB. Police Inter, repli SansSerif.
- Structure fixe : barre latérale + barre supérieure (fil d'Ariane) + zone centrale en cartes.
- Champs obligatoires marqués *, erreur en rouge, suppression en bouton rouge isolé.
- Chaque écran gère ses états : chargement, vide, données, erreur, succès.

## Méthode de travail
- Ne modifier QUE les fichiers demandés. Ne jamais toucher à pom.xml, schema_mysql.sql, seed.sql ou ui/components sans le signaler explicitement.
- Toujours fournir les tests JUnit associés et la liste des fichiers modifiés.
- Après chaque réponse : expliquer en 5 lignes ce que fait le code et comment le tester.