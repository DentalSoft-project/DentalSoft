-- ============================================================================
-- 12_lignes_facture.sql
-- M6 : copies figées des détails facturés, choix validé par Souhayl.
-- Cible : MySQL 8.0.16+ ; dépend de 07_factures.sql.
-- Aucune dépendance directe au catalogue ni aux interventions modifiables.
-- ============================================================================

USE dentalsoftbd;
SET NAMES utf8mb4;

-- Le service copie libellé/quantité/prix dans la transaction de facturation,
-- vérifie le total et interdit les modifications après validation (RG-09).
-- Ces invariants entre tables ne sont pas garantis par les CHECK ci-dessous.
CREATE TABLE ligne_facture (
    id                          BIGINT         NOT NULL AUTO_INCREMENT,
    facture_id                  BIGINT         NOT NULL,
    position                    INT            NOT NULL,
    libelle_acte_snapshot       VARCHAR(120)   NOT NULL,
    quantite                    INT            NOT NULL,
    prix_unitaire               DECIMAL(12,2)  NOT NULL,
    date_creation               DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_derniere_modification  DATETIME       NULL DEFAULT NULL,
    cree_par                    BIGINT         NULL,
    modifie_par                 BIGINT         NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_ligne_facture_position UNIQUE (facture_id, position),
    CONSTRAINT fk_ligne_facture_facture
        FOREIGN KEY (facture_id) REFERENCES facture (id)
            ON UPDATE CASCADE
            ON DELETE RESTRICT,
    CONSTRAINT chk_ligne_facture_position CHECK (position > 0),
    CONSTRAINT chk_ligne_facture_quantite CHECK (quantite > 0),
    CONSTRAINT chk_ligne_facture_prix CHECK (prix_unitaire >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
