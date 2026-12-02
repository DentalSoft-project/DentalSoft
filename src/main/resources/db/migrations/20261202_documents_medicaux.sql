-- Tables du catalogue médicament, des ordonnances et des certificats médicaux.
-- Les dossiers restent des références externes; la consultation est vérifiée par le service.
USE dentalsoftbd;

CREATE TABLE IF NOT EXISTS medicament_module (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(150) NOT NULL,
    forme VARCHAR(80) NOT NULL,
    dosage VARCHAR(80) NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_derniere_modification DATETIME NULL DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_medicament_module_identite (nom, forme, dosage)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ordonnance_module (
    id BIGINT NOT NULL AUTO_INCREMENT,
    dossier_id BIGINT NOT NULL,
    consultation_id BIGINT NOT NULL,
    date_ordonnance DATE NOT NULL,
    statut VARCHAR(12) NOT NULL DEFAULT 'ACTIF',
    motif_annulation VARCHAR(500) NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_derniere_modification DATETIME NULL DEFAULT NULL,
    cree_par BIGINT NULL,
    modifie_par BIGINT NULL,
    PRIMARY KEY (id),
    KEY idx_ordonnance_module_dossier (dossier_id),
    KEY idx_ordonnance_module_consultation (consultation_id),
    CONSTRAINT fk_ordonnance_module_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation_module (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_ordonnance_module_statut CHECK (statut IN ('ACTIF', 'ANNULE')),
    CONSTRAINT chk_ordonnance_module_annulation
        CHECK ((statut = 'ANNULE' AND motif_annulation IS NOT NULL)
            OR (statut = 'ACTIF' AND motif_annulation IS NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS prescription_module (
    id BIGINT NOT NULL AUTO_INCREMENT,
    ordonnance_id BIGINT NOT NULL,
    medicament_id BIGINT NOT NULL,
    nom_medicament_snapshot VARCHAR(150) NOT NULL,
    forme_snapshot VARCHAR(80) NOT NULL,
    dosage_snapshot VARCHAR(80) NOT NULL,
    posologie VARCHAR(200) NOT NULL,
    quantite INT NOT NULL,
    duree_jours INT NOT NULL,
    instructions VARCHAR(500) NOT NULL DEFAULT '',
    PRIMARY KEY (id),
    KEY idx_prescription_module_ordonnance (ordonnance_id),
    KEY idx_prescription_module_medicament (medicament_id),
    CONSTRAINT fk_prescription_module_ordonnance
        FOREIGN KEY (ordonnance_id) REFERENCES ordonnance_module (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_prescription_module_medicament
        FOREIGN KEY (medicament_id) REFERENCES medicament_module (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_prescription_module_quantite CHECK (quantite > 0),
    CONSTRAINT chk_prescription_module_duree CHECK (duree_jours > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS certificat_medical_module (
    id BIGINT NOT NULL AUTO_INCREMENT,
    dossier_id BIGINT NOT NULL,
    consultation_id BIGINT NOT NULL,
    date_emission DATE NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    duree_jours INT NOT NULL,
    motif TEXT NOT NULL,
    note_medecin TEXT NULL,
    statut VARCHAR(12) NOT NULL DEFAULT 'ACTIF',
    motif_annulation VARCHAR(500) NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_derniere_modification DATETIME NULL DEFAULT NULL,
    cree_par BIGINT NULL,
    modifie_par BIGINT NULL,
    PRIMARY KEY (id),
    KEY idx_certificat_module_dossier (dossier_id),
    KEY idx_certificat_module_consultation (consultation_id),
    CONSTRAINT fk_certificat_module_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation_module (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_certificat_module_dates CHECK (date_fin >= date_debut),
    CONSTRAINT chk_certificat_module_duree CHECK (duree_jours > 0),
    CONSTRAINT chk_certificat_module_statut CHECK (statut IN ('ACTIF', 'ANNULE')),
    CONSTRAINT chk_certificat_module_annulation
        CHECK ((statut = 'ANNULE' AND motif_annulation IS NOT NULL)
            OR (statut = 'ACTIF' AND motif_annulation IS NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
