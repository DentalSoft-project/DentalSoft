-- ============================================================================
-- 12_audit_sauvegarde.sql
-- M2 : journal d'audit (RG6) et historique des sauvegardes
-- Dépend de : 00_base_cabinet.sql
-- utilisateur_id / cree_par : références logiques, sans FK.
-- ============================================================================

USE dentalsoftbd;

SET NAMES utf8mb4;

CREATE TABLE journal_audit (
                               id              BIGINT       NOT NULL AUTO_INCREMENT,
                               utilisateur_id  BIGINT       NULL,
                               action          VARCHAR(120) NOT NULL,
                               ressource       VARCHAR(120) NOT NULL,
                               detail          TEXT         NULL,
                               date_action     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               PRIMARY KEY (id),
                               KEY idx_audit_date (date_action),
                               KEY idx_audit_utilisateur (utilisateur_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE sauvegarde (
                            id              BIGINT       NOT NULL AUTO_INCREMENT,
                            nom_fichier     VARCHAR(255) NOT NULL,
                            chemin_acces    VARCHAR(500) NOT NULL,
                            taille_ko       BIGINT       NOT NULL DEFAULT 0,
                            date_creation   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            cree_par        BIGINT       NULL,
                            PRIMARY KEY (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;