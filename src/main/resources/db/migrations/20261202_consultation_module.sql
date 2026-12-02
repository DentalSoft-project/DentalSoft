USE dentalsoftbd;

CREATE TABLE IF NOT EXISTS consultation_module_acte (
    id BIGINT NOT NULL AUTO_INCREMENT,
    libelle VARCHAR(150) NOT NULL,
    categorie VARCHAR(100) NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    prix DECIMAL(10, 2) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    UNIQUE KEY uk_consultation_module_acte_libelle (libelle)
);

CREATE TABLE IF NOT EXISTS consultation_module (
    id BIGINT NOT NULL AUTO_INCREMENT,
    dossier_id BIGINT NOT NULL,
    medecin_id BIGINT NOT NULL,
    rdv_id BIGINT NULL,
    date_consultation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    observation TEXT NULL,
    statut VARCHAR(16) NOT NULL DEFAULT 'EN_COURS',
    date_derniere_modification DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_consultation_module_rdv (rdv_id),
    KEY idx_consultation_module_dossier (dossier_id),
    KEY idx_consultation_module_statut (statut)
);

CREATE TABLE IF NOT EXISTS consultation_module_intervention (
    id_intervention BIGINT NOT NULL AUTO_INCREMENT,
    id_consultation BIGINT NOT NULL,
    id_acte BIGINT NOT NULL,
    libelle_acte_snapshot VARCHAR(150) NOT NULL,
    dent VARCHAR(20) NULL,
    quantite INT NOT NULL,
    prix_unitaire DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id_intervention),
    KEY idx_consultation_module_intervention_consultation (id_consultation),
    CONSTRAINT fk_consultation_module_intervention_consultation
        FOREIGN KEY (id_consultation) REFERENCES consultation_module (id),
    CONSTRAINT fk_consultation_module_intervention_acte
        FOREIGN KEY (id_acte) REFERENCES consultation_module_acte (id),
    CONSTRAINT chk_consultation_module_intervention_quantite CHECK (quantite > 0),
    CONSTRAINT chk_consultation_module_intervention_prix CHECK (prix_unitaire >= 0)
);

INSERT IGNORE INTO consultation_module_acte (libelle, categorie, description, prix, actif) VALUES
    ('Consultation générale', 'Consultation', 'Tarif de démonstration à valider par le cabinet.', 150.00, TRUE),
    ('Consultation de contrôle', 'Consultation', 'Tarif de démonstration à valider par le cabinet.', 100.00, TRUE),
    ('Consultation en urgence', 'Consultation', 'Tarif de démonstration à valider par le cabinet.', 250.00, TRUE),
    ('Détartrage', 'Prévention', 'Tarif de démonstration à valider par le cabinet.', 450.00, TRUE),
    ('Détartrage avec polissage', 'Prévention', 'Tarif de démonstration à valider par le cabinet.', 600.00, TRUE),
    ('Application de fluor', 'Prévention', 'Tarif de démonstration à valider par le cabinet.', 150.00, TRUE),
    ('Scellement des sillons', 'Prévention', 'Tarif de démonstration à valider par le cabinet.', 250.00, TRUE),
    ('Soin carie (composite)', 'Soins conservateurs', 'Tarif de démonstration à valider par le cabinet.', 500.00, TRUE),
    ('Composite étendu', 'Soins conservateurs', 'Tarif de démonstration à valider par le cabinet.', 700.00, TRUE),
    ('Traitement endodontique (dent antérieure)', 'Endodontie', 'Tarif de démonstration à valider par le cabinet.', 1200.00, TRUE),
    ('Traitement endodontique (molaire)', 'Endodontie', 'Tarif de démonstration à valider par le cabinet.', 1800.00, TRUE),
    ('Extraction simple', 'Chirurgie dentaire', 'Tarif de démonstration à valider par le cabinet.', 350.00, TRUE),
    ('Extraction dent de sagesse simple', 'Chirurgie dentaire', 'Tarif de démonstration à valider par le cabinet.', 700.00, TRUE),
    ('Extraction chirurgicale dent de sagesse', 'Chirurgie dentaire', 'Tarif de démonstration à valider par le cabinet.', 1500.00, TRUE),
    ('Radiographie rétro-alvéolaire', 'Radiologie', 'Tarif de démonstration à valider par le cabinet.', 150.00, TRUE),
    ('Radiographie panoramique', 'Radiologie', 'Tarif de démonstration à valider par le cabinet.', 300.00, TRUE),
    ('Couronne céramo-métallique', 'Prothèse dentaire', 'Tarif de démonstration à valider par le cabinet.', 2500.00, TRUE),
    ('Couronne en zircone', 'Prothèse dentaire', 'Tarif de démonstration à valider par le cabinet.', 3500.00, TRUE),
    ('Prothèse amovible partielle', 'Prothèse dentaire', 'Tarif de démonstration à valider par le cabinet.', 2500.00, TRUE),
    ('Gouttière occlusale', 'Prothèse dentaire', 'Tarif de démonstration à valider par le cabinet.', 1200.00, TRUE);
