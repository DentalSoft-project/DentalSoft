-- ============================================================================
-- 14_messages_parametres.sql
-- Messagerie interne entre utilisateurs du cabinet et paramètres système.
-- Cible : MySQL 8.0.16+ ; inclus dans install.sql et docker/init-db.sh.
-- ============================================================================

USE dentalsoftbd;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS message_interne (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    expediteur_id       BIGINT         NOT NULL,
    destinataire_id     BIGINT         NOT NULL,
    objet               VARCHAR(160)   NOT NULL,
    contenu             TEXT           NOT NULL,
    lu                  BOOLEAN        NOT NULL DEFAULT FALSE,
    date_envoi          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_message_destinataire (destinataire_id, lu, date_envoi),
    KEY idx_message_expediteur (expediteur_id, date_envoi),
    CONSTRAINT fk_message_expediteur
        FOREIGN KEY (expediteur_id) REFERENCES utilisateurs (id_utilisateur)
            ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_message_destinataire
        FOREIGN KEY (destinataire_id) REFERENCES utilisateurs (id_utilisateur)
            ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS parametres_systeme (
    cle                         VARCHAR(80)    NOT NULL,
    valeur                      VARCHAR(500)   NOT NULL,
    description                 VARCHAR(255)   NULL,
    date_derniere_modification  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (cle)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

INSERT IGNORE INTO parametres_systeme (cle, valeur, description) VALUES
    ('cabinet.horaires', 'Lun - Sam : 09:00 - 18:00', 'Horaires d''ouverture du cabinet'),
    ('rdv.duree_defaut_min', '30', 'Durée par défaut d''un rendez-vous en minutes'),
    ('facturation.devise', 'MAD', 'Devise utilisée pour les factures et paiements'),
    ('facturation.tva_pct', '0', 'Taux de TVA appliqué aux actes dentaires (%)'),
    ('notifications.rappel_rdv_heures', '24', 'Délai de rappel automatique avant RDV (heures)'),
    ('sauvegarde.auto_active', 'true', 'Activation de la sauvegarde quotidienne automatique');
