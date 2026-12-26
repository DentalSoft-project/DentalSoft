# DentalSoft v2.0 — Gestion complète de cabinets dentaires

Application desktop Java 17 (Swing FlatLaf + JavaFX `AgendaFX` / Salle d'attente animée + MySQL 8) respectant une architecture MVC stricte (zéro SQL dans l'UI).

> **Rapport complet (Workflow Agenda → File d'attente → Consultation → Facturation/Caisse, Diagramme de cas d'utilisation, Sprints et Audit Sécurité)** : voir [`docs/RAPPORT-ARCHITECTURE-WORKFLOW-SECURITE.md`](docs/RAPPORT-ARCHITECTURE-WORKFLOW-SECURITE.md).

## Nouveautés majeures (v2.0)
- **Navigation centrée sur le parcours patient** : **Agenda** en page de départ, **Patients**, **File d'attente / Salle d'attente** (JavaFX animée), **Situation financière** et **Caisse** séparées, **Tableau de bord**, **Dossier médical** (point d'entrée des consultations), **Profil** et **À propos**.
- **Multi-cabinet & multi-secrétaires** : l'administrateur gère plusieurs cabinets (`cabinet_medical`) et associe plusieurs secrétaires à un même médecin (`medecin_secretaire`) avec diffusion des notifications à toutes ses secrétaires.
- **Règles cliniques & Facturation automatique** : ordonnances et certificats débloqués uniquement après clôture ; génération automatique du `FacturationClotureDTO`, mise à jour de la Situation financière et création automatique de la facture (anti-double-facturation).
- **Transverse** : Thème Clair / Sombre synchronisé Swing + JavaFX, internationalisation **FR / EN / AR (RTL)** dynamique, module **Charges** retiré.

---

Ce document présente les modules Java disponibles pour les consultations, les
dossiers médicaux, l'authentification, les rôles et la gestion du personnel, ainsi
que le schéma MySQL partagé du projet. Il couvre également le catalogue des
médicaments et la gestion des ordonnances et certificats médicaux.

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
- Gérer les médicaments des catalogues général et de prescription : ajout,
  modification, archivage et réactivation.
- Créer, consulter, modifier et annuler des ordonnances avec une ou plusieurs
  prescriptions; le nom, la forme et le dosage du médicament sont conservés comme
  instantané sur chaque ligne.
- Créer, consulter, modifier et annuler des certificats médicaux; leur durée est
  calculée en comptant les dates de début et de fin inclusivement.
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
Le module médical comprend aussi le catalogue des médicaments et les parcours de
création, consultation, modification et annulation des ordonnances et certificats,
accessibles depuis l'écran de consultation. Le schéma SQL inclut également les
tables prévues pour les rendez-vous, factures et paiements, dont les parcours
métier complets restent à développer. L'exécution nécessite une configuration
locale de MySQL et l'installation manuelle du schéma.

| Acteur | Fonctionnalités et limites |
|---|---|
| **Administrateur** | Gérer les utilisateurs, rôles et permissions, consulter l'audit et administrer les référentiels selon ses droits. |
| **Médecin** | Démarrer et suivre une consultation, ajouter des actes, saisir une observation et gérer le statut; consulter et modifier les notes cliniques avec les permissions requises; gérer les médicaments, ordonnances et certificats de ses consultations. |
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
| `src/main/java/ma/dentalsoft/ui/views/OrdonnanceDialog.java`, `CertificatMedicalDialog.java` | Fenêtres ouvertes depuis la consultation pour créer, consulter, modifier et annuler des documents médicaux. |
| `src/main/java/ma/dentalsoft/ui/views/CatalogueMedicamentsDialog.java` | Fenêtre Swing de gestion du catalogue des médicaments, accessible depuis la rédaction d'une ordonnance. |
| `src/main/resources/db/migrations/20261202_consultation_module.sql` | Migration additive : crée les tables propres au module et insère des actes d'exemple sans réinitialiser les actes déjà présents. |
| `src/main/java/ma/dentalsoft/domain/Medicament.java`, `OrdonnanceMedicament.java`, `Ordonnance.java`, `Prescription.java`, `CertificatMedical.java` | Modèles métier du référentiel général, du catalogue dédié aux ordonnances et des documents médicaux. |
| `src/main/java/ma/dentalsoft/dto/` | DTOs d'entrée/sortie pour le catalogue, les ordonnances, leurs lignes et les certificats. |
| `src/main/java/ma/dentalsoft/repository/api/MedicamentRepository.java`, `OrdonnanceMedicamentRepository.java`, `OrdonnanceRepository.java`, `CertificatMedicalRepository.java` | Contrats JDBC du référentiel général et des agrégats propres aux documents médicaux. |
| `src/main/java/ma/dentalsoft/repository/impl/jdbc_mysql/JdbcMedicamentRepository.java`, `JdbcOrdonnanceMedicamentRepository.java`, `JdbcOrdonnanceRepository.java`, `JdbcCertificatMedicalRepository.java` | Persistance JDBC du référentiel général et du catalogue dédié aux ordonnances, ainsi que des documents médicaux. |
| `src/main/java/ma/dentalsoft/service/MedicamentService.java`, `OrdonnanceService.java`, `CertificatMedicalService.java` | Validation, contrôle des rôles et règles métier du catalogue de prescription et des documents. |
| `src/main/resources/db/migrations/20261202_documents_medicaux.sql` | Migration additive du catalogue de prescription (`medicament_module`), des ordonnances, prescriptions et certificats. |
| `src/test/java/ma/dentalsoft/service/DocumentMedicalServiceTest.java` | Tests des validations, des règles de dates inclusives et du motif obligatoire. |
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
| `pom.xml` | Java 25 et dépendances Maven, dont MySQL, FlatLaf, jBCrypt et les moteurs JUnit 4/5. |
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

- Java 25 ou plus récent.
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

Elle crée uniquement :

- `consultation_module_acte` : catalogue des actes;
- `consultation_module` : consultations;
- `consultation_module_intervention` : actes effectués.

Après cette migration, appliquez également
`src/main/resources/db/migrations/20261202_documents_medicaux.sql`. Cette seconde
migration crée `medicament_module`, `ordonnance_module`, `prescription_module` et
`certificat_medical_module`; `medicament_module` est le catalogue dédié aux
ordonnances, distinct du référentiel général `medicament`. Elle ne supprime ni ne
remplace aucune donnée. Les ordonnances et certificats référencent
`consultation_module`; l'identifiant du dossier reste une référence externe,
vérifiée par le service contre la consultation. Exécutez les migrations dans cet
ordre sur la base `dentalsoftbd`.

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

Après installation du schéma et configuration JDBC, lancez l'application avec
`mvn compile exec:java`. Le démarrage ouvre l'écran de connexion; les écrans et
opérations sont soumis aux permissions de l'utilisateur authentifié. Aucun rôle
ni identifiant médecin fictif n'est créé automatiquement.

Les services des ordonnances et certificats imposent un rôle médecin. Une
consultation annulée ne peut pas recevoir de nouveaux documents. Les documents
actifs peuvent être modifiés ou annulés; l'annulation conserve le document et son
motif au lieu de le supprimer. Les médicaments archivés restent consultables dans
les anciennes prescriptions, mais ne peuvent pas être prescrits de nouveau. La
modification met à jour le document actif; les versions antérieures des lignes
modifiées ne sont pas conservées.

## Intégration avec l'application

Après connexion, le menu du médecin ouvre les parcours **Consultations**,
**Ordonnances** et **Certificats**. Le médecin recherche puis sélectionne un
patient pour démarrer une consultation, consulter l'historique de ses
consultations, ou ouvrir les documents liés à l'une de ses consultations.
Les entrées restent filtrées selon les permissions du rôle connecté.

Depuis l'écran de consultation, les boutons **Ordonnance** et **Certificat**
ouvrent les fenêtres dédiées; le catalogue des médicaments est accessible depuis
la rédaction d'une ordonnance. Ces actions respectent la session authentifiée et
les vérifications de rôle et de propriété des services.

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
- Les ordonnances et certificats sont réservés au médecin associé à la consultation.
- La durée du certificat inclut les dates de début et de fin; une période sur une
  seule journée vaut donc un jour.
- Une ordonnance doit contenir au moins une prescription, liée à un médicament actif.
- Le catalogue n'efface pas un médicament : il peut être archivé puis réactivé.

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

`ma.dentalsoft.service.MedicamentService` expose `listerTous`, `listerActifs`,
`trouverParId`, `ajouter`, `modifier` et `changerDisponibilite` pour le catalogue
de prescription. `OrdonnanceService` et
`CertificatMedicalService` exposent la création, la consultation par identifiant,
la liste par dossier ou consultation, la modification et l'annulation motivée.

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
