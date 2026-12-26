# DentalSoft v2.0 — Rapport Workflow, Cas d'Utilisation, Sprints et Sécurité

## 1. Workflow global du parcours patient

Le flux complet relie l'entrée **Agenda (partie de Zineb)** jusqu'à la sortie **Facturation / Caisse (partie de Souhayl)**, avec transitions de statut strictes :
**`PLANIFIE` → `EN_ATTENTE` → `APPELE` → `EN_CONSULTATION` → `CLOTURE`**.

```mermaid
flowchart LR
    A["1. Agenda hebdomadaire (Entrée — Zineb)\nSecrétaire crée Patient + RDV\nStatut : PLANIFIE"] --> B["2. Arrivée & Salle d'attente (JavaFX)\nSecrétaire vérifie RDV du jour\nConfirme présence → EN_ATTENTE\nNotifie le Médecin"]
    B --> C["3. Appel du patient\nMédecin clique « Appeler le patient »\nStatut : APPELE\nNotifie TOUTES ses secrétaires"]
    C --> D["4. Dossier médical & Consultation\nOuverte depuis le Dossier médical\nStatut : EN_CONSULTATION\nActes + Interventions"]
    D --> E["5. Clôture de la consultation\nStatut : TERMINEE / CLOTURE\nDébloque Ordonnance & Certificat\nGénère FacturationClotureDTO"]
    E --> F["6. Situation financière & Facturation\n(Sortie — Souhayl)\nMaj Situation financière\nFacture auto (anti-doublon)\nNotifie les secrétaires"]
    F --> G["7. Caisse & Encaissement\nSecrétaire vérifie, imprime A4\n(compteur nb_impressions)\net encaisse le paiement"]
```

---

## 2. Diagramme de cas d'utilisation (point de départ : Agenda)

```mermaid
flowchart TB
    subgraph Acteurs
        ADM(["Administrateur"])
        SEC(["Secrétaire"])
        MED(["Médecin"])
    end

    subgraph "Système DentalSoft (Départ : Agenda)"
        UC_AG["UC1 : Consulter / Planifier l'Agenda hebdomadaire (Point de départ)"]
        UC_PAT["UC2 : Gérer les Patients & Dossiers administratifs"]
        UC_FA["UC3 : Gérer la Salle d'attente (Présence / Appel / Suivi temps réel)"]
        UC_DOSS["UC4 : Consulter le Dossier médical & Ouvrir une Consultation"]
        UC_CONS["UC5 : Saisir Actes, Interventions & Clôturer la consultation"]
        UC_DOC["UC6 : Rédiger Ordonnance & Certificat médical (Post-clôture uniquement)"]
        UC_SF["UC7 : Consulter la Situation financière (Total, Payé, Reste)"]
        UC_CAISSE["UC8 : Vérifier, Imprimer Factures & Encaisser en Caisse"]
        UC_DASH["UC9 : Consulter le Tableau de bord par rôle"]
        UC_CAB["UC10 : Gérer Multi-cabinets & Associer Médecin ↔ Secrétaires"]
        UC_SEC["UC11 : Gérer Utilisateurs, Rôles, Sessions & Journal d'audit"]
        UC_PREF["UC12 : Changer Thème (Clair/Sombre), Langue (FR/EN/AR RTL) & Profil"]
    end

    SEC --> UC_AG
    SEC --> UC_PAT
    SEC --> UC_FA
    SEC --> UC_SF
    SEC --> UC_CAISSE
    SEC --> UC_DASH
    SEC --> UC_PREF

    MED --> UC_AG
    MED --> UC_PAT
    MED --> UC_FA
    MED --> UC_DOSS
    UC_DOSS --> UC_CONS
    UC_CONS -. "après clôture uniquement" .-> UC_DOC
    UC_CONS -. "génère DTO & facture auto" .-> UC_SF
    MED --> UC_SF
    MED --> UC_CAISSE
    MED --> UC_DASH
    MED --> UC_PREF

    ADM --> UC_CAB
    ADM --> UC_SEC
    ADM --> UC_DASH
    ADM --> UC_PREF
```

> **Note :** Le module **Gestion des charges** a été entièrement retiré du périmètre fonctionnel, du code source, du schéma SQL, des permissions et des sprints.

---

## 3. Découpage des Sprints (mis à jour)

| Sprint / Module | Périmètre fonctionnel | État |
|---|---|---|
| **M1 — Sécurité, Utilisateurs, Cabinets** | Authentification BCrypt, RBAC, expiration de session (15 min), audit, gestion multi-cabinets (`cabinet_medical`), association 1-N médecin ↔ secrétaires (`medecin_secretaire`). | ✅ Validé |
| **M2 — Référentiels & Patients** | Gestion des patients avec isolation par cabinet (`patient.cabinet_id`), assurances, catalogues d'actes, antécédents et médicaments, sauvegardes. | ✅ Validé |
| **M3 — Dossier médical** | Dossier médical unique par patient, notes cliniques confidentielles, point d'entrée unique des consultations (supprimé de la barre principale). | ✅ Validé |
| **M4 — Agenda & Salle d'attente (Zineb)** | Agenda hebdomadaire JavaFX (`AgendaFX`) en **page de départ**, indisponibilités, salle d'attente JavaFX animée (`FileAttentePanel`, 200–400 ms, chrono live, salles, notifications médecin ↔ toutes ses secrétaires). | ✅ Validé |
| **M5 — Consultations & Documents** | Saisie des actes/interventions, modification/suppression, clôture clinique, verrouillage strict d'Ordonnance & Certificat médical **après clôture uniquement** (UI + Service). | ✅ Validé |
| **M6 — Situation financière, Facturation & Caisse (Souhayl)** | `FacturationClotureDTO` généré à la clôture, mise à jour automatique de la Situation financière (module distinct de la Caisse), génération automatique de facture (anti-double-facturation), notification des secrétaires, suivi des impressions A4, encaissements. *(Module Charges supprimé)* | ✅ Validé |
| **Transverse — UX, Dashboards, i18n** | 3 Dashboards par rôle (Admin par cabinet, Secrétaire avec factures imprimées/RDV/clôtures, Médecin avec file d'attente et recettes Jour/Semaine/Mois), animations KPI, Thème Clair/Sombre synchronisé Swing + JavaFX, i18n FR/EN/AR avec RTL dynamique, page « À propos ». | ✅ Validé |

---

## 4. Audit et durcissement de la sécurité (§7)

| Axe de sécurité | Mesure vérifiée / appliquée | Fichiers clés |
|---|---|---|
| **Authentification & Mots de passe** | Hachage BCrypt (`PasswordHasher`), messages d'erreur génériques (compte inactif = mot de passe erroné), jamais de mot de passe en clair. | `AuthServiceImpl`, `PasswordHasher` |
| **Contrôle des rôles (RBAC)** | Vérification systématique des rôles et `Permission` dans la couche Service (indépendamment de la visibilité des menus UI). | `SessionManager`, `CabinetServiceImpl`, `FileAttenteServiceImpl`, `OrdonnanceService`, `CertificatMedicalService`, `PatientServiceImpl`, `FactureServiceImpl` |
| **Isolation multi-cabinets** | Colonne `patient.cabinet_id` + filtrage automatique par `cabinetId` dans `PatientServiceImpl` / `JdbcPatientRepository` et `FileAttenteServiceImpl` pour les non-Admin. | `15_multi_cabinet_file_attente.sql`, `PatientServiceImpl`, `JdbcPatientRepository` |
| **Validation des entrées** | Validation stricte des identifiants, montants `BigDecimal`, dates, CIN, téléphone, email, motifs et transitions d'état côté métier. | Services `ma.dentalsoft.service.*` |
| **Prévention injections SQL** | 100 % des requêtes paramétrées via `PreparedStatement` ; 0 SQL dans la couche `ma.dentalsoft.ui.*` (DoD §9). | Repositories `ma.dentalsoft.repository.impl.jdbc_mysql.*` |
| **Expiration des sessions** | Timeout d'inactivité configurable (15 min par défaut), invalidation complète à la déconnexion, garde sur tous les services. | `SessionManager` |
| **Secrets hors du code** | `JdbcConnectionFactory` privilégie les variables d'environnement (`DENTALSOFT_DB_URL`, `DENTALSOFT_DB_USER`, `DENTALSOFT_DB_PASS`) ; mot de passe retiré du `docker/Dockerfile` et paramétré via `${MYSQL_ROOT_PASSWORD}` dans `docker-compose.yml`. | `JdbcConnectionFactory`, `docker/Dockerfile`, `docker-compose.yml` |
| **Confidentialité des logs** | Aucune donnée médicale (diagnostic, observations, prescriptions, certificats) n'est journalisée dans `LOGGER` ou `System.out`. | Ensemble de `src/main/java` |
