# DentalSoft — consultations et dossiers médicaux

Ce document décrit les fichiers, le fonctionnement et les prérequis du module de
gestion des consultations, des interventions et du catalogue des actes, ainsi que
les dossiers médicaux, le catalogue des médicaments, les ordonnances et les
certificats médicaux.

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
- Ajouter, modifier, archiver et réactiver les médicaments du catalogue.
- Créer, consulter, modifier et annuler des ordonnances avec une ou plusieurs
  prescriptions; le nom, la forme et le dosage du médicament sont conservés comme
  instantané sur chaque ligne.
- Créer, consulter, modifier et annuler des certificats médicaux; leur durée est
  calculée en comptant les dates de début et de fin inclusivement.
- Créer un dossier médical, consulter les notes confidentielles et les modifier.

## État d'avancement et acteurs

Le projet comprend les règles métier, la persistance JDBC et les interfaces Swing
du module de consultation, du catalogue des actes et des médicaments, des
ordonnances et des certificats médicaux. Les fenêtres des documents sont ouvertes
depuis la consultation. Des services permettent aussi de créer et consulter les
dossiers médicaux et de modifier leurs notes confidentielles. L'utilisation avec
une base réelle nécessite la configuration locale de MySQL et l'exécution manuelle
des migrations; l'authentification réelle et le raccordement complet aux modules
patients, rendez-vous et facturation restent à intégrer.

| Acteur | Fonctionnalités et limites |
|---|---|
| **Médecin** | Acteur principal des consultations : démarrer et suivre une consultation, ajouter des actes, saisir une observation et gérer le statut. Peut consulter et modifier les notes confidentielles, gérer le catalogue des médicaments et produire/gérer les ordonnances et certificats de ses consultations. |
| **Administrateur** | Peut gérer le catalogue des actes et créer un dossier médical. Les opérations cliniques de consultation restent réservées au médecin. |
| **Secrétaire** | Le rôle est reconnu par le contrôle d'accès, mais les services documentés ici ne lui accordent pas l'accès aux notes confidentielles et ne définissent pas d'autre fonction métier dédiée. |
| **Patient** | Les dossiers et consultations sont associés à un identifiant patient/dossier; le patient n'a pas d'interface ni d'opération utilisateur dans ces modules. |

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
| `src/main/java/ma/dentalsoft/domain/Medicament.java`, `Ordonnance.java`, `Prescription.java`, `CertificatMedical.java` | Modèles métier du catalogue et des documents médicaux. |
| `src/main/java/ma/dentalsoft/dto/` | DTOs d'entrée/sortie pour le catalogue, les ordonnances, leurs lignes et les certificats. |
| `src/main/java/ma/dentalsoft/repository/api/MedicamentRepository.java`, `OrdonnanceRepository.java`, `CertificatMedicalRepository.java` | Contrats JDBC des trois agrégats persistés. |
| `src/main/java/ma/dentalsoft/repository/impl/jdbc_mysql/JdbcMedicamentRepository.java`, `JdbcOrdonnanceRepository.java`, `JdbcCertificatMedicalRepository.java` | Persistance JDBC transactionnelle et requêtes de lecture/modification/annulation. |
| `src/main/java/ma/dentalsoft/service/MedicamentService.java`, `OrdonnanceService.java`, `CertificatMedicalService.java` | Validation, contrôle des rôles et règles métier. |
| `src/main/resources/db/migrations/20261202_documents_medicaux.sql` | Migration additive des tables de médicaments, ordonnances, prescriptions et certificats. |
| `src/test/java/ma/dentalsoft/service/DocumentMedicalServiceTest.java` | Tests des validations, des règles de dates inclusives et du motif obligatoire. |
| `src/test/java/ma/dentalsoft/service/ConsultationServiceImplTest.java` | Tests des règles de consultation : transitions, rendez-vous unique, actes, quantité, total, observation et historique. |
| `src/test/java/ma/dentalsoft/service/CatalogueActesServiceTest.java` | Tests du catalogue : ajout/modification, archivage, doublons, tarifs négatifs et contrôle des droits. |
| `src/test/java/ma/dentalsoft/service/InMemoryConsultationModuleRepository.java` | Faux dépôt en mémoire utilisé uniquement par les tests de consultation. |
| `src/test/java/ma/dentalsoft/service/InMemoryActeCatalogueRepository.java` | Faux dépôt en mémoire utilisé uniquement par les tests du catalogue et du service. |
| `pom.xml` | Version Java 17 et dépendances Maven, dont le pilote MySQL, FlatLaf et JUnit. |
| `src/main/resources/application.properties.example` | Exemple des propriétés JDBC attendues; ce n'est pas le fichier de configuration réellement chargé. |

### Fichiers partagés ou historiques

| Fichier | Rôle et relation avec ce module |
|---|---|
| `src/main/java/ma/dentalsoft/config/JdbcConnectionFactory.java` | Ouvre les connexions JDBC en lisant `/application.properties`. |
| `src/main/java/ma/dentalsoft/security/SessionManager.java` | Fournit `hasAccess(...)` et conserve l'identifiant du médecin connecté, utilisé lors de la création d'une consultation. |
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
  pour créer les tables du module.

### Configuration de la base

`JdbcConnectionFactory` charge le fichier `src/main/resources/application.properties`.
Configurez-y les propriétés `dataSource.driver`, `dataSource.url`, `dataSource.user`
et `dataSource.pass`, en vous inspirant de
`src/main/resources/application.properties.example`.

Gardez les vrais identifiants de base de données locaux : ne les inscrivez pas dans
ce README et ne les publiez pas dans le dépôt.

### Migration

La migration n'est pas exécutée automatiquement par l'application. Avant d'ouvrir
le module, exécutez
`src/main/resources/db/migrations/20261202_consultation_module.sql` sur
`dentalsoftbd` avec MySQL Workbench ou un outil MySQL équivalent.

Elle crée uniquement :

- `consultation_module_acte` : catalogue des actes;
- `consultation_module` : consultations;
- `consultation_module_intervention` : actes effectués.

Après cette migration, appliquez également
`src/main/resources/db/migrations/20261202_documents_medicaux.sql`. Cette seconde
migration crée `medicament_module`, `ordonnance_module`, `prescription_module` et
`certificat_medical_module`; elle ne supprime ni ne remplace aucune donnée. Les
ordonnances et certificats référencent `consultation_module`; l'identifiant du
dossier reste une référence externe, vérifiée par le service contre la consultation.
Exécutez les migrations dans cet ordre sur la base `dentalsoftbd`.

La table des interventions a des clés étrangères uniquement vers les deux tables
du module. Les identifiants `dossier_id`, `medecin_id` et `rdv_id` sont conservés
comme références externes; la migration ne crée ni ne modifie les tables patient,
rendez-vous, facturation, droits/permissions ou antécédents.

### Tests

Depuis la racine `DentalSoft` :

```powershell
mvn test
```

Les tests unitaires des règles métier et validations ne nécessitent pas de connexion
MySQL. Ils ne remplacent pas un test d'intégration après l'application des migrations
sur votre base.

Les services des ordonnances et certificats imposent un rôle médecin. Une
consultation annulée ne peut pas recevoir de nouveaux documents. Les documents
actifs peuvent être modifiés ou annulés; l'annulation conserve le document et son
motif au lieu de le supprimer. Les médicaments archivés restent consultables dans
les anciennes prescriptions, mais ne peuvent pas être prescrits de nouveau. La
modification met à jour le document actif; les versions antérieures des lignes
modifiées ne sont pas conservées.

## Intégration avec l'application

Pour afficher les interfaces pendant le développement, lancez `org.example.App`
ou `ma.dentalsoft.ui.views.CatalogueActesDialog`. Le lanceur de démonstration
ouvre directement le catalogue et la consultation; depuis l'en-tête de la
consultation, les boutons **Ordonnance** et **Certificat** ouvrent les fenêtres
correspondantes. La rédaction d'une ordonnance permet aussi de gérer le catalogue
des médicaments. Le lanceur simule temporairement un médecin avec l'identifiant
`1`. Le lancement direct de
`ma.dentalsoft.ui.views.ConsultationPanel` active cette session de démonstration
uniquement si aucune session n'est déjà active. **Ces modes ne doivent pas être utilisés en production** :
remplacez cette simulation par l'ouverture de session réelle lors de
l'intégration finale.

Pour ouvrir une consultation en mode démonstration, le lanceur utilise le dossier
d'identifiant `1` et l'identifiant du médecin connecté. Le rendez-vous est
facultatif et n'est pas demandé par ce lanceur; la création enregistre une
consultation sans rendez-vous dans la base configurée. En production, ouvrez le
module depuis le dossier du patient concerné afin de transmettre son vrai
identifiant, plutôt que d'utiliser ce dossier de démonstration.

Dans l'application finale, lancez le module depuis une session médecin
authentifiée qui transmet aussi son identifiant médecin à
`SessionManager.login(login, "MEDECIN", medecinId)`. L'identifiant du dossier
doit être fourni par le module appelant ou choisi par l'utilisateur :

```java
new ConsultationPanel(dossierId, medecinId, rdvId); // démarrer une consultation
new ConsultationPanel(consultationId);              // ouvrir une consultation existante
```

`rdvId` peut être `null` si la consultation n'est pas liée à un rendez-vous. La
vue attend une session médecin dans `SessionManager`. Dans l'application
complète, utilisez les identifiants renvoyés par les modules qui gèrent les
dossiers, les médecins et les rendez-vous; ne demandez pas à l'utilisateur de
les deviner.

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
- JUnit 3 (`TestCase`, `assertEquals`, `assertTrue`, `assertFalse`, `fail`) :
  assertions des tests.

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

`MedicamentService` expose `listerTous`, `listerActifs`, `trouverParId`,
`ajouter`, `modifier` et `changerDisponibilite`. `OrdonnanceService` et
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
