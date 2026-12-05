-- ============================================================================
-- 12_audit_sessions.sql
-- M1 : sessions applicatives persistées et journal d'audit append only.
-- Dépend de : 02_utilisateurs_roles.sql
-- ============================================================================

USE dentalsoftbd;

SET NAMES utf8mb4;

CREATE TABLE session_utilisateur (
    id_session                  BIGINT         NOT NULL AUTO_INCREMENT,
    utilisateur_id              BIGINT         NULL,
    debut                       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    derniere_activite           DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expiration                  DATETIME       NOT NULL,
    etat                        VARCHAR(20)    NOT NULL,
    PRIMARY KEY (id_session),
    INDEX idx_session_utilisateur_etat_expiration (etat, expiration),
    INDEX idx_session_utilisateur_utilisateur_debut (utilisateur_id, debut),
    CONSTRAINT fk_session_utilisateur
        FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs (id_utilisateur)
            ON UPDATE CASCADE
            ON DELETE SET NULL,
    CONSTRAINT chk_session_utilisateur_etat
        CHECK (etat IN ('ACTIVE', 'FERMEE', 'EXPIREE', 'FERMEE_ADMIN'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE journal_audit (
    id_audit                    BIGINT         NOT NULL AUTO_INCREMENT,
    horodatage                  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    utilisateur_id              BIGINT         NULL,
    action                      VARCHAR(50)    NOT NULL,
    ressource                   VARCHAR(50)    NOT NULL,
    detail                      VARCHAR(255)   NOT NULL,
    PRIMARY KEY (id_audit),
    INDEX idx_journal_audit_utilisateur_date (utilisateur_id, horodatage),
    INDEX idx_journal_audit_action_date (action, horodatage)
    -- Référence logique : une suppression de compte ne doit jamais altérer l'historique.
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
