-- ============================================================================
-- 12_audit_sauvegarde.sql
-- M2 : historique des sauvegardes
-- Le journal d'audit partagé est créé par 12_audit_sessions.sql.
-- Dépend de : 00_base_cabinet.sql
-- utilisateur_id / cree_par : références logiques, sans FK.
-- ============================================================================

USE dentalsoftbd;

SET NAMES utf8mb4;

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