# Audit de sécurité M1

Date : 1 décembre 2026
Périmètre : contrôle des secrets, authentification, traces, emplacement du SQL,
dépendances, expiration de session et autorisations des services M1. Le rapport a été
établi sans correction ; après validation de suivi, l'écart #2 ci-dessous a été corrigé.

## Résultat des contrôles

La revue de sécurité déléguée n'a signalé aucune vulnérabilité dans les changements
qu'elle a examinés. Son retour ne fournit toutefois pas de détail par contrôle ni de
preuves ligne par ligne ; les statuts ci-dessous ne valent donc pas certification
exhaustive de tout le dépôt.

| Contrôle | Résultat |
|---|---|
| Mots de passe en clair | Aucun mot de passe en clair relevé dans les éléments examinés. |
| Hashes et secrets | Écart relevé dans le seed de développement, détaillé ci-dessous. |
| Messages de connexion | Aucun écart signalé par la revue déléguée. |
| `printStackTrace()` | Aucun écart signalé par la revue déléguée. |
| SQL hors des DAO | Aucun écart signalé par la revue déléguée. Les scripts SQL de schéma/seed sont hors de cette règle de couches applicatives. |
| Dépendances interdites | Aucune dépendance interdite signalée ; le projet utilise Java/Swing/JDBC et ne déclare pas de framework applicatif ou d'ORM interdit. |
| Expiration et autorisations des services M1 | Aucun écart signalé par la revue déléguée dans les services M1 examinés. |

## Écarts et limites constatés

| # | Niveau | Fichier et lignes | Constat |
|---|---|---|---|
| 1 | Moyen | `src/main/resources/db/seed/dev_seed.sql:50,56,62` | Le seed versionné contient trois hashes BCrypt utilisables pour les comptes de démonstration. Ce ne sont pas des mots de passe en clair, mais ce sont bien des hashes de comptes actifs livrés avec le dépôt ; ils permettent une attaque hors ligne si les mots de passe de démonstration sont faibles ou connus. |
| 2 | Élevé — corrigé | `src/main/java/ma/dentalsoft/service/impl/ConsultationServiceImpl.java:89-100` | `calculerTotalConsultation` ne vérifiait ni la session ni une permission avant de retourner le total. Le service exige maintenant `CONSULTATIONS_CONSULTER` depuis la session applicative unique ; les tests couvrent médecin, secrétaire et session fermée. |
| 3 | Limite de couverture | `src/main/java/ma/dentalsoft/service/api/ConsultationService.java:7-16` | L'API ne propose aucune opération d'enregistrement d'une observation clinique. Le test d'intégration peut vérifier le refus d'accès au parcours clinique existant et les droits `DOSSIER_CLINIQUE`/`CONSULTATIONS`, mais ne peut pas démontrer qu'une observation n'est pas persistée par un service qui n'existe pas. L'implémentation actuelle est en outre une simulation en mémoire (`ConsultationServiceImpl.java:20-21`). |

L'écart #1 et la limite #3 restent documentés uniquement ; aucun seed ni service
d'enregistrement d'observation n'a été modifié.

## Mise à jour Décembre 2026 (Audit global v2.0)

- **Secrets & Docker** : `JdbcConnectionFactory` supporte désormais les variables d'environnement (`DENTALSOFT_DB_URL`, `DENTALSOFT_DB_USER`, `DENTALSOFT_DB_PASS`) ; le mot de passe en dur a été retiré de `docker/Dockerfile` au profit de `docker-compose.yml`.
- **Isolation multi-cabinets** : ajout de `patient.cabinet_id` et filtrage automatique dans `PatientServiceImpl` et `FileAttenteServiceImpl` pour les profils non-Admin.
- **Clôture clinique & anti-double-facturation** : `OrdonnanceService` et `CertificatMedicalService` exigent désormais une consultation clôturée (`TERMINEE`/`CLOTURE`), et `FactureServiceImpl.facturerConsultationCloturee` bloque toute double facturation.
- Voir le rapport complet dans [`docs/RAPPORT-ARCHITECTURE-WORKFLOW-SECURITE.md`](RAPPORT-ARCHITECTURE-WORKFLOW-SECURITE.md).
