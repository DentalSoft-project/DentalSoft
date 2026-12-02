# DentalSoft — consultations, dossiers et authentification

Ce document présente les modules Java disponibles pour les consultations, les
dossiers médicaux, l'authentification, les rôles et la gestion du personnel, ainsi
que le schéma MySQL partagé du projet.

## Fonctions disponibles

- Démarrer une consultation avec les identifiants du dossier, du médecin et, si
  applicable, du rendez-vous.
- Empêcher qu'un même rendez-vous soit associé à plusieurs consultations.
- Ajouter des actes actifs du catalogue, avec la dent concernée et une quantité.
- Conserver le libellé et le prix unitaire de l'acte au moment où il est réalisé.
- Calculer et afficher le total avec `BigDecimal`.
- Enregistrer une observation clinique.
- Suspendre, reprendre, terminer ou annuler une consultation, selon les transitions
  autorisées.
- Consulter l'historique des consultations d'un dossier.
- Ajouter, modifier, archiver et réactiver les actes du catalogue.
- Créer un dossier médical, consulter les notes confidentielles et les modifier.
- Authentifier les utilisateurs et contrôler les opérations avec des permissions
  liées aux rôles.
- Gérer les profils utilisateurs, les rôles, les sessions actives et le journal
  d'audit.
- Rechercher et créer des patients avec leur dossier médical.

## État d'avancement et acteurs

Les branches intégrées apportent deux ensembles : le module consultation/dossier
médical et le module d'authentification, rôles, sessions, profils et audit. Les
services, dépôts JDBC, écrans Swing et règles d'accès correspondants sont présents.
Le schéma SQL inclut aussi les tables prévues pour les rendez-vous, documents,
factures et paiements, mais leurs parcours métier complets restent à développer.
L'exécution nécessite une configuration locale de MySQL et l'installation manuelle
du schéma.

| Acteur | Fonctionnalités et limites |
|---|---|
| **Administrateur** | Gérer les utilisateurs, rôles et permissions, consulter l'audit et administrer les référentiels selon ses droits. |
| **Médecin** | Démarrer et suivre une consultation, ajouter des actes, saisir une observation et gérer le statut; consulter et modifier les notes cliniques avec les permissions requises. |
| **Secrétaire** | Utiliser les fonctions de gestion des patients et du profil qui lui sont accordées; les notes cliniques restent protégées par permission. |
| **Patient** | Ses données et son dossier sont gérés par les utilisateurs du cabinet; aucun accès patient autonome n'est inclus dans ces écrans. |

Les tarifs insérés par la migration sont des **exemples**. Ils doivent être remplacés
ou vérifiés selon les tarifs du cabinet avant utilisation réelle.

## Fichiers du module

| Fichier | Contenu |
|---|---|
| `src/main/java/ma/dentalsoft/domain/Acte.java` | Modèle immuable d'un acte du catalogue : identifiant, libellé, catégorie, description, prix et état actif/archivé. `toString()` retourne le libellé affiché dans la liste Swing. |
| `src/main/java/ma/dentalsoft/domain/Consultation.java` | Modèle d'une consultation : références au dossier, au médecin et au rendez-vous, date, observation et statut. |
| `src/main/java/ma/dentalsoft/domain/Intervention.java` | Modèle d'un acte effectué : références, libellé conservé, dent, quantité et prix unitaire. `getSousTotal()` calcule quantité × prix. |
| `src/main/java/ma/dentalsoft/service/api/ConsultationService.java` | Contrat des opérations de consultation : création, lecture, historique, interventions, total, observation et transitions de statut. |
| `src/main/java/ma/dentalsoft/service/impl/ConsultationServiceImpl.java` | Règles métier : accès médecin, validation des identifiants et quantités, actes actifs, transitions autorisées et délégation aux dépôts JDBC. |
| `src/main/java/ma/dentalsoft/service/CatalogueActesService.java` | Règles du catalogue : validation des libellés, catégories et prix; gestion des droits; ajout, modification et archivage/réactivation. |
| `src/main/java/ma/dentalsoft/repository/api/ConsultationModuleRepository.java` | Contrat de persistance des consultations et interventions. |
| `src/main/java/ma/dentalsoft/repository/api/ActeCatalogueRepository.java` | Contrat de persistance des actes du catalogue. |
| `src/main/java/ma/dentalsoft/repository/impl/jdbc_mysql/JdbcConsultationModuleRepository.java` | Requêtes JDBC pour créer, lire et mettre à jour les consultations, les interventions, les observations et les totaux. |
| `src/main/java/ma/dentalsoft/repository/impl/jdbc_mysql/JdbcActeCatalogueRepository.java` | Requêtes JDBC pour lister, ajouter, modifier, archiver et réactiver les actes. |
| `src/main/java/ma/dentalsoft/ui/views/ConsultationPanel.java` | Écran Swing de consultation : sélection d'acte, quantité, dent, observation, récapitulatif, historique et actions de statut. |
| `src/main/java/ma/dentalsoft/ui/views/CatalogueActesDialog.java` | Fenêtre Swing de gestion du catalogue, avec tableau, formulaire d'ajout/modification et actions d'archivage. |
| `src/main/resources/db/migrations/20261202_consultation_module.sql` | Migration additive : crée les tables propres au module et insère des actes d'exemple sans réinitialiser les actes déjà présents. |
| `src/test/java/ma/dentalsoft/service/ConsultationServiceImplTest.java` | Tests des règles de consultation : transitions, rendez-vous unique, actes, quantité, total, observation et historique. |
| `src/test/java/ma/dentalsoft/service/CatalogueActesServiceTest.java` | Tests du catalogue : ajout/modification, archivage, doublons, tarifs négatifs et contrôle des droits. |
| `src/test/java/ma/dentalsoft/service/InMemoryConsultationModuleRepository.java` | Faux dépôt en mémoire utilisé uniquement par les tests de consultation. |
| `src/test/java/ma/dentalsoft/service/InMemoryActeCatalogueRepository.java` | Faux dépôt en mémoire utilisé uniquement par les tests du catalogue et du service. |
| `src/main/java/ma/dentalsoft/config/ApplicationContext.java` | Crée et relie les dépôts JDBC et services configurés, puis les fournit aux contrôleurs. |
| `src/main/java/ma/dentalsoft/session/SessionManager.java` | Gère la session active, son expiration par inactivité et les permissions accordées. |
| `src/main/java/ma/dentalsoft/ui/views/LoginPanel.java` | Écran Swing de connexion. |
| `src/main/java/ma/dentalsoft/service/impl/AuthServiceImpl.java` | Vérifie les identifiants et ouvre une session authentifiée. |
| `src/main/java/ma/dentalsoft/service/impl/PatientServiceImpl.java` | Recherche et crée les patients et dossiers dans une transaction; les permissions sont contrôlées dans le service. |
| `src/main/java/ma/dentalsoft/ui/views/PatientPanel.java` | Écran Swing de recherche, pagination et création de patients. |
| `src/main/java/ma/dentalsoft/repository/impl/jdbc_mysql/JdbcPatientRepository.java` | Requêtes JDBC pour insérer, rechercher et paginer les patients. |
| `src/main/resources/db/seed/assurances_seed.sql` | Données d'assurances fictives requises par la liste du formulaire patient. |
| `src/main/resources/db/install.sql` | Installe le schéma MySQL partagé; voir `src/main/resources/db/README.md`. |
| `pom.xml` | Java 17 et dépendances Maven, dont MySQL, FlatLaf, jBCrypt et les moteurs JUnit 4/5. |
| `src/main/resources/application.properties.example` | Exemple de configuration JDBC et de classes de dépôts/services; à copier en configuration locale. |

### Fichiers partagés ou historiques

| Fichier | Rôle et relation avec ce module |
|---|---|
| `src/main/java/ma/dentalsoft/config/JdbcConnectionFactory.java` | Ouvre les connexions JDBC en lisant `/application.properties`. |
| `src/main/java/ma/dentalsoft/security/SessionManager.java` | Façade de compatibilité historique; la session applicative et ses permissions sont gérées par `ma.dentalsoft.session.SessionManager`. |
| `src/main/java/ma/dentalsoft/domain/StatutConsultation.java` | Enumération existante des quatre statuts. Le dépôt JDBC du module persiste actuellement leurs noms sous forme de chaînes. |
| `src/main/java/ma/dentalsoft/repository/api/ConsultationRepository.java` | Ancien contrat de dépôt pour la table `consultation`; il n'est pas utilisé par le flux isolé décrit ici. |
| `src/main/java/ma/dentalsoft/repository/impl/jdbc_mysql/JdbcConsultationRepository.java` | Ancienne implémentation JDBC associée à `ConsultationRepository`; elle reste distincte des nouvelles tables `consultation_module*`. |

Le dépôt historique `ConsultationRepository` / `JdbcConsultationRepository` vise
la table `consultation`. Le flux documenté ici utilise volontairement
`ConsultationModuleRepository` / `JdbcConsultationModuleRepository` et les tables
`consultation_module*`, afin de garder son schéma séparé.

## Installation et lancement

### Prérequis

- Java 17 ou plus récent.
- Maven.
- MySQL compatible avec le connecteur déclaré dans `pom.xml`.
- Une base nommée `dentalsoftbd` et un compte disposant des droits nécessaires
  pour créer les tables de l'application.

### Configuration de la base

Installez d'abord le schéma avec les instructions de
`src/main/resources/db/README.md`. `JdbcConnectionFactory` charge ensuite
`src/main/resources/application.properties`. Créez ce fichier localement à partir
de `src/main/resources/application.properties.example`, puis configurez
`dataSource.driver`, `dataSource.url`, `dataSource.user` et `dataSource.pass`.
L'exemple fournit aussi les classes d'implémentation attendues pour les dépôts et
le service d'authentification.

Gardez les vrais identifiants de base de données locaux : ne les inscrivez pas dans
ce README et ne les publiez pas dans le dépôt.

### Migration

`install.sql` installe le schéma général, mais ne crée pas les tables isolées du
module de consultation. Après cette installation, exécutez séparément la migration
additive suivante sur `dentalsoftbd` avec MySQL Workbench ou un outil MySQL équivalent :

`src/main/resources/db/migrations/20261202_consultation_module.sql`

Cette migration crée uniquement :

Elle crée uniquement :

- `consultation_module_acte` : catalogue des actes;
- `consultation_module` : consultations;
- `consultation_module_intervention` : actes effectués.

La table des interventions a des clés étrangères uniquement vers les deux tables
du module. Les identifiants `dossier_id`, `medecin_id` et `rdv_id` sont conservés
comme références externes; la migration ne crée ni ne modifie les tables patient,
rendez-vous, facturation, droits/permissions ou antécédents. L'application n'exécute
pas automatiquement les scripts SQL. Pour alimenter le sélecteur d'assurances du
formulaire patient, exécutez aussi `src/main/resources/db/seed/assurances_seed.sql`.

### Tests

Depuis la racine `DentalSoft` :

```powershell
mvn test
```

Les tests unitaires utilisent des faux dépôts ou des objets en mémoire. Les tests
d'intégration de persistance et de services nécessitent une base MySQL de test et
un `application.properties` local valide; ne les exécutez pas sur une base partagée.

## Intégration avec l'application

Après installation du schéma et configuration JDBC, lancez l'application avec
`mvn compile exec:java`. Le démarrage ouvre l'écran de connexion; les écrans et
opérations sont soumis aux permissions de l'utilisateur authentifié. Aucun rôle
ni identifiant médecin fictif n'est créé automatiquement.

Le module de consultation doit recevoir les identifiants réels du dossier, du
médecin et, facultativement, du rendez-vous depuis le module appelant :

```java
new ConsultationPanel(dossierId, medecinId, rdvId); // démarrer une consultation
new ConsultationPanel(consultationId);              // ouvrir une consultation existante
```

`rdvId` peut être `null` si la consultation n'est pas liée à un rendez-vous. La
vue attend une session médecin authentifiée et vérifie que l'identifiant fourni
correspond à l'utilisateur connecté. Les valeurs d'exemple éventuelles dans les
écrans de test ne constituent pas des données chargées depuis la base.

## Règles et détails de fonctionnement

- Les statuts utilisés sont `EN_COURS`, `SUSPENDUE`, `TERMINEE` et `ANNULEE`.
- Seule une consultation `EN_COURS` accepte une intervention.
- Une consultation suspendue peut être reprise sur un prochain rendez-vous qui
  n'est pas déjà associé à une autre consultation.
- Une consultation terminée ou annulée ne peut plus être modifiée; une consultation
  suspendue peut conserver son observation et être annulée.
- Un acte archivé reste présent dans le catalogue et dans l'historique, mais ne
  peut plus être sélectionné pour une nouvelle intervention.
- Le prix et le libellé de l'intervention sont enregistrés comme instantané :
  modifier ensuite le catalogue ne change pas les anciennes interventions.
- L'historique est filtré par identifiant de dossier.
- Les données du dossier, du médecin et du rendez-vous ne sont pas modifiées par
  ce module. Le module stocke seulement leurs identifiants et ne vérifie pas leur
  existence auprès des autres dépôts. L'application appelante doit transmettre
  des identifiants valides.
- Le total de consultation est un récapitulatif de soins; la création d'une
  facture reste du ressort du module de facturation.

## API Java standard utilisée

Les éléments ci-dessous sont des classes ou méthodes préexistantes de Java/JDBC
et Swing, et non des fonctions métier créées par ce module :

- `BigDecimal` : calcul monétaire sans arithmétique `double`; `add`,
  `multiply`, `compareTo`, `setScale` et `toPlainString` sont utilisés pour les
  totaux et l'affichage.
- `List.copyOf`, `Stream.toList`, `stream`, `filter` et `Optional` : manipulation
  et lecture des collections/résultats.
- `String.trim`, `String.isBlank`, `String.equals` et `Long.parseLong` :
  normalisation et validation des saisies.
- `LocalDateTime.now` : valeur de date/heure initiale d'une consultation.
- JDBC (`Connection`, `PreparedStatement`, `ResultSet`,
  `Statement.RETURN_GENERATED_KEYS`) : exécution des requêtes paramétrées,
  lecture des lignes et récupération des identifiants générés.
- Swing (`JComboBox`, `JTable`, `AbstractTableModel`, `JOptionPane`,
  `SwingUtilities.invokeLater`) : composants d'interface, formulaires, tableaux,
  confirmations et exécution sur le thread d'interface.
- JUnit 4/Vintage et JUnit 5 : prise en charge des anciens tests `TestCase` et des
  tests actuels avec annotations Jupiter.

Les méthodes telles que `demarrerConsultation`, `ajouterIntervention`,
`terminerConsultation`, `annulerConsultation`, `listerActifs` et
`calculerTotalConsultation` sont, elles, des méthodes métier du projet.

## Opérations métier principales

`ConsultationService` expose les opérations suivantes; les identifiants de
consultation, dossier, médecin, acte et rendez-vous sont des `Long` :

| Méthode | Résultat et règle principale |
|---|---|
| `demarrerConsultation(dossierId, medecinId, rdvId)` | Crée une consultation `EN_COURS`; un rendez-vous ne peut être réutilisé. |
| `trouverConsultation(consultationId)` | Recharge une consultation existante. |
| `listerConsultationsDossier(dossierId)` | Retourne l'historique du dossier. |
| `listerInterventions(consultationId)` | Recharge les interventions et leurs prix snapshots. |
| `ajouterIntervention(consultationId, acteId, dent, quantite)` | Ajoute un acte actif uniquement si la consultation est `EN_COURS`; la quantité doit être positive. |
| `calculerTotalConsultation(consultationId)` | Retourne la somme des sous-totaux en `BigDecimal`. |
| `enregistrerObservation(consultationId, observation)` | Enregistre l'observation si la consultation est en cours ou suspendue. |
| `suspendreConsultation(consultationId)` | Autorisé uniquement depuis `EN_COURS`. |
| `reprendreConsultation(consultationId, prochainRdvId)` | Autorisé uniquement depuis `SUSPENDUE`, avec un rendez-vous non utilisé. |
| `terminerConsultation(consultationId)` | Passe une consultation `EN_COURS` à `TERMINEE`. |
| `annulerConsultation(consultationId)` | Passe une consultation `EN_COURS` ou `SUSPENDUE` à `ANNULEE`. |

`CatalogueActesService` expose `listerTous`, `listerActifs`, `ajouter`,
`modifier` et `changerDisponibilite`. Les opérations d'écriture sont réservées
aux rôles `MEDECIN` et `ADMIN`; l'ajout d'intervention et les opérations
cliniques sont réservés au rôle `MEDECIN`.

## Limites à connaître

- Les identifiants externes sont validés comme nombres positifs, mais leur
  existence n'est pas vérifiée ici afin de ne pas dépendre des tables des autres
  modules.
- Le module ne modifie pas une intervention déjà enregistrée et ne propose pas
  encore sa suppression. Vérifiez une intervention avant de terminer la
  consultation.
- Les tarifs initiaux sont des exemples et doivent être validés par le cabinet.
- La migration doit être appliquée manuellement avant le premier lancement avec
  la base.
