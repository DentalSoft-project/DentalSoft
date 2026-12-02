-- ============================================================================
-- M6 : migration additive depuis le schéma antérieur au 19/11/2026.
-- Client mysql, depuis la racine du dépôt ; une seule exécution.
-- Prérequis : facture et notification existent ; ligne_facture et date_lecture
-- n'existent pas. Ne pas lancer après l'installation neuve actualisée.
-- Tester sur une copie jetable avant toute application autorisée en équipe.
-- Le DDL MySQL effectue des commits implicites : pas de rollback global.
-- En cas d'échec partiel, inspecter le schéma avant de reprendre.
-- ============================================================================
USE dentalsoftbd;
SET NAMES utf8mb4;

SOURCE src/main/resources/db/schema/12_lignes_facture.sql;

ALTER TABLE notification
    ADD COLUMN date_lecture DATETIME NULL DEFAULT NULL AFTER date_notification;

-- Notifications existantes : non lues faute d'historique de lecture.
-- Aucun backfill automatique des factures : les interventions actuelles ne
-- prouvent pas les détails historiques. Une reprise doit être validée à part.
