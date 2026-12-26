-- ============================================================================
-- 15_multi_cabinet_file_attente.sql
-- Multi-cabinet, multi-secrétaire par médecin, salle d'attente et suivi
-- des impressions de factures.
-- ============================================================================

USE dentalsoftbd;

SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- Association N-N : un médecin peut avoir plusieurs secrétaires
-- (et ses notifications sont diffusées à toutes ses secrétaires).
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS medecin_secretaire (
    medecin_id     BIGINT   NOT NULL,
    secretaire_id  BIGINT   NOT NULL,
    date_creation  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cree_par       BIGINT   NULL,
    PRIMARY KEY (medecin_id, secretaire_id),
    KEY idx_ms_secretaire (secretaire_id),
    CONSTRAINT fk_ms_medecin
        FOREIGN KEY (medecin_id) REFERENCES utilisateurs (id_utilisateur)
            ON UPDATE CASCADE
            ON DELETE CASCADE,
    CONSTRAINT fk_ms_secretaire
        FOREIGN KEY (secretaire_id) REFERENCES utilisateurs (id_utilisateur)
            ON UPDATE CASCADE
            ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- Isolation multi-cabinet sur patient
-- ----------------------------------------------------------------------------
ALTER TABLE patient
    ADD COLUMN cabinet_id BIGINT NULL AFTER id_assurance,
    ADD KEY idx_patient_cabinet (cabinet_id),
    ADD CONSTRAINT fk_patient_cabinet
        FOREIGN KEY (cabinet_id) REFERENCES cabinet_medical (id)
            ON UPDATE CASCADE
            ON DELETE RESTRICT;

-- ----------------------------------------------------------------------------
-- Salle d'attente / salle de soin associée à un rendez-vous
-- ----------------------------------------------------------------------------
ALTER TABLE rdv
    ADD COLUMN salle VARCHAR(60) NULL DEFAULT 'Salle 1' AFTER statut;

-- ----------------------------------------------------------------------------
-- Suivi des impressions de factures (dashboard secrétaire)
-- ----------------------------------------------------------------------------
ALTER TABLE facture
    ADD COLUMN imprimee_at DATETIME NULL AFTER motif_annulation,
    ADD COLUMN nb_impressions INT NOT NULL DEFAULT 0 AFTER imprimee_at;
