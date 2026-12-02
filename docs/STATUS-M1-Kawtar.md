# État du lot M1 — Kawtar

Analyse du dépôt au 30/11/2026. Ce document est un état des lieux, pas une validation métier complète. Aucun fichier appartenant aux autres lots n'a été modifié.

## Périmètre des lots

| Lot | Ce qui est présent dans le dépôt | État observé |
|---|---|---|
| **M1 — utilisateurs, rôles, permissions, authentification** | Entités `Utilisateur`, `Staff`, `Admin`, `Medecin`, `Secretaire`, `Role`, `Permission`; dépôts JDBC utilisateurs/rôles; service et écran de connexion; deux gestionnaires de session concurrents; tables SQL utilisateurs/rôles/permissions et comptes fictifs. | Connexion fonctionnelle dans sa forme de base. La gestion des comptes/rôles, l'application effective des droits et plusieurs règles de sécurité sont absentes ou à reprendre (détails ci-dessous). |
| **Patients / dossiers** | `Patient`, `DossierMedical`, DTOs, dépôts JDBC, `PatientServiceImpl` et tests d'intégration `PatientServiceImplTest`. SQL dans `03_patients_dossiers.sql`. | La création/recherche et la création transactionnelle du dossier sont déjà implémentées; ce code et ses tests appartiennent à ce lot, pas à M1. |
| **RDV / agenda** | DDL dans `04_agenda_rdv.sql` pour agendas, indisponibilités et rendez-vous. | Pas de service, dépôt ni écran RDV/agenda correspondant repéré. |
| **Consultations / interventions** | Entités, API/service et `ConsultationPanel`; DDL dans `05_consultations_interventions.sql`. | Prototype incomplet : stockage en mémoire, médecin fictif, vérification par l'ancien gestionnaire de session, pas de dépôt JDBC. `ConsultationPanel` crée aussi une session fictive. |
| **Référentiels** | DDL `01_referentiels.sql` (assurance, acte, antécédent, médicament) et seed de catalogue de démonstration. | Structures et données fictives présentes; pas d'interface/service de gestion des référentiels repéré. |
| **Finance** | DDL pour factures, paiements, caisse et vue financière dans `07` à `11`. | Schéma présent; pas de services/dépôts/UI de finance repérés. |

Les autres domaines ont donc déjà des fichiers, notamment du SQL partagé. Ne pas les modifier pour compléter M1 sans coordination avec leurs responsables.

## M1 — déjà en place

- **Modèle de base** : `Utilisateur` porte un rôle unique; les sous-types `Admin`, `Medecin` et `Secretaire` existent. Le médecin expose sa spécialité et la secrétaire son CNSS et sa commission.
- **Persistance de lecture** : `UtilisateurRepoImpl` retrouve un compte par login/id ou liste les comptes; `RoleRepoImpl` lit les rôles et leurs permissions depuis `role_permissions`. Les requêtes utilisent `PreparedStatement` et le mapping des rôles vers les sous-types est manuel.
- **Connexion** : `AuthServiceImpl` valide les champs, recherche le compte, vérifie son hash et refuse un compte inactif. La connexion réussie ouvre une session.
- **UI de connexion** : `LoginPanel` délègue le travail JDBC à un `SwingWorker`, désactive les champs pendant l'opération et réactive l'écran dans `done()`. `AppFrame` passe de la connexion à l'accueil et permet de se déconnecter.
- **Permissions en session** : `ma.dentalsoft.session.SessionManager` copie les permissions à la connexion, les expose en lecture seule et offre `peut(...)`. Cela correspond au principe où les modifications prennent effet à la prochaine connexion.
- **SQL initial** : `02_utilisateurs_roles.sql` définit les tables `roles`, `role_permissions`, `utilisateurs`, l'unicité de login/CIN, un rôle obligatoire et des champs de profil. `dev_seed.sql` prévoit trois comptes fictifs et renseigne les droits de base.
- **Navigation partielle** : `MainPanel` affiche les entrées de menu selon ces permissions et le rôle dans l'en-tête; la page Profil affiche les informations de session et permissions.

## Incomplet ou à corriger dans M1

1. **Hash de mot de passe non conforme à la règle du projet** : `shared/PasswordHasher.java` utilise PBKDF2; les trois hashes du seed sont également PBKDF2. La règle du projet impose BCrypt. Toute migration doit prévoir le format en base et le renouvellement ou la migration des hashes de développement; ne pas toucher les comptes réels sans stratégie.
2. **Messages d'authentification** : un login inconnu et un mauvais mot de passe ont le même message, mais un compte désactivé reçoit un message distinct. La spécification M1 exige le même message générique pour compte inactif et mot de passe erroné.
3. **Droits non garantis côté service** : `RoleManagementServiceImpl` exige maintenant la permission ROLES correspondante pour chaque opération de rôle; d'autres services de domaines doivent encore vérifier eux-mêmes leurs droits. Le menu masqué dans `MainPanel` ne remplace pas un contrôle d'autorisation dans chaque service.
4. **Gestion des permissions trop grossière** : l'enum comporte seulement six permissions `GERER_*`, pas les six actions par ressource (consulter, créer, modifier, supprimer, archiver, imprimer). Les droits hérités du médecin ne sont pas modélisés comme règle explicite; le seed lui attribue une partie des mêmes permissions que la secrétaire. Rien n'empêche non plus d'accorder un droit clinique à un Admin lors d'une future édition de rôles.
5. **Session dupliquée et incompatible** : `ma.dentalsoft.session.SessionManager` est la session utilisée par l'authentification Swing; `ma.dentalsoft.security.SessionManager` est un autre singleton statique basé sur login/rôle. Le prototype Consultation et le DTO clinique utilisent cette seconde classe. Les deux états peuvent diverger et leurs API/règles ne sont pas équivalentes. À unifier avec les autres lots avant tout changement transversal.
6. **Persistance de session et audit** : le script `12_audit_sessions.sql` définit désormais `session_utilisateur` et `journal_audit`; les connexions/déconnexions et mutations sensibles du repository utilisateurs sont tracées avec des détails fixes sans données de compte. Le service permet de lire l'historique des connexions et les sessions actives, et de fermer une session avec permission Admin. Le journal n'expose que l'ajout et la lecture, sans opération de modification/suppression.
7. **Expiration et fermeture** : `SessionManager` expire la session après inactivité configurable; `AppFrame` détecte l'expiration et ferme les fenêtres protégées. Les activités sont répercutées périodiquement dans la session persistée; la fermeture utilisateur/expiration est journalisée de façon asynchrone hors EDT.
8. **Écrans M1 manquants** : pas d'écran Swing pour lister, créer, modifier, désactiver ou supprimer des utilisateurs, éditer les rôles/permissions, réinitialiser/changer un mot de passe, ni gérer les sessions actives ou les journaux d'audit. Les services de rôles et d'audit existent désormais, mais `MainPanel` affiche encore « module à venir » pour ces écrans. `ProfilPanel` est en lecture seule : aucune édition des coordonnées ni changement de mot de passe.
9. **Règles métier non appliquées** : pas de validation de l'email, du CIN et des champs métier spécifiques à la création/modification des comptes; pas de contrôle du dernier Admin actif, de l'auto-suppression Admin, de la désactivation plutôt que suppression si l'utilisateur est référencé, ni de blocage de suppression d'un rôle utilisé. Le schéma rend le CIN nullable, alors que le login est unique et le rôle unique obligatoire. La spécification parle d'au moins un rôle; le schéma/code ne permettent qu'un seul rôle.
10. **Profil Java incomplet** : `Utilisateur` ne porte que nom, prénom, login, hash, actif et rôle. Les coordonnées et identifiants présents en SQL (email, CIN, téléphone, etc.) ne sont pas mappés; les champs métier du médecin/secrétaire sont les seules informations spécifiques exposées.
11. **Erreur technique à rendre générique** : le flux UI affiche une erreur technique distincte et fait `printStackTrace()`; `JdbcConnectionFactory` inclut URL, message SQL et détails de configuration dans l'exception. La règle projet exige un message utilisateur générique et des logs techniques sans données sensibles.
12. **Couverture des tests M1** : des tests unitaires couvrent le hachage, l'authentification, les permissions et la session; des tests MySQL couvrent le repository utilisateurs et l'audit/session. Les tests d'intégration nécessitent une base jetable réinstallée avec le script 12.

## Fichiers partagés à ne toucher qu'avec précaution

Ces fichiers influencent plusieurs lots ou l'exécution de l'application. Les changements M1 qui les concernent doivent être coordonnés et ne doivent pas casser les dépendances existantes.

| Fichier(s) | Pourquoi c'est partagé / précaution |
|---|---|
| `pom.xml` | Dépendances et versions communes à toute l'application et aux tests. Ne pas modifier sans accord explicite. |
| `src/main/java/ma/dentalsoft/config/ApplicationContext.java` | Composition commune des beans JDBC et services. L'ordre actuel câble `RoleRepo`, `UtilisateurRepo` puis `AuthService`; ajouter la gestion M1 peut affecter tous les démarrages. |
| `src/main/resources/db/install.sql` | Point d'entrée commun de tous les scripts de schéma; l'ordre d'installation est une dépendance transversale. |
| `src/main/resources/db/schema/00_base_cabinet.sql` | Base et cabinet référencés par les utilisateurs et plusieurs modules. |
| `src/main/resources/db/schema/01_referentiels.sql` | Référentiels des modules cliniques et de facturation. |
| `src/main/resources/db/schema/02_utilisateurs_roles.sql` | Schéma M1, mais partagé avec les clés étrangères/auteurs des autres domaines; ne pas renommer tables/colonnes sans adapter leurs DDL et dépôts. |
| `src/main/resources/db/schema/03_patients_dossiers.sql` à `06_documents_medicaux.sql` | Patients, RDV, consultations et documents; dépendances avec le cabinet, les utilisateurs et auteurs. |
| `src/main/resources/db/schema/07_factures.sql` à `11_vues_financieres.sql` | Facturation, paiements, caisse, notifications et vue financière; dépendent aussi des utilisateurs/auteurs. |
| `src/main/resources/db/seed/dev_seed.sql` | Seed M1 des rôles/comptes, mais il initialise également le cabinet et les permissions utilisées par d'autres modules. |
| `src/main/resources/db/seed/dev_catalogues_seed.sql` | Données de démonstration utilisées par les référentiels et modules métier. |
| `src/test/resources/db/schema_checks.sql` | Vérifie le schéma complet sur une base jetable; adapter les attentes si un DDL partagé change. |
| `src/main/resources/db/README.md` | Contrat d'installation et décisions transversales documentés pour tous les lots. |
| `src/main/java/ma/dentalsoft/ui/components/**` | Composants Swing communs (cartes, tables, champs, boutons, badges). Une modification de comportement ou de style peut affecter toutes les vues. Fichiers présents : `CardPanel.java`, `badges/BadgeStyle.java`, `badges/BadgeStyles.java`, `badges/StatusBadge.java`, `buttons/ButtonFactory.java`, `buttons/ButtonStyle.java`, `buttons/ButtonStyles.java`, `forms/FormFieldPanel.java`, `tables/TableStyler.java`. |

Configuration à garder hors dépôt : `src/main/resources/application.properties.example` ne contient que l'instruction de copie; l'application attend un `application.properties` local avec les propriétés JDBC et les noms de classes de beans. Ne pas ajouter de secret à l'exemple ni au dépôt.

## Règle de périmètre pour la suite

M1 peut avancer dans ses entités/services/repos/UI dédiés et ses tests associés, en évitant les classes `security.SessionManager` et `session.SessionManager` en parallèle. Le schéma M1 et son seed touchent toutefois les références communes : annoncer et coordonner les modifications DDL/seed. Ne pas modifier `pom.xml`, les autres schémas/seed, `ApplicationContext` ou `ui/components` sans accord explicite.

**Fichier créé pour cette demande :** `docs/STATUS-M1-Kawtar.md`. Aucun fichier source, SQL, composant partagé ou fichier d'un autre lot n'a été modifié.
