-- ============================================================================
-- dev_seed.sql — données fictives de développement uniquement
-- À exécuter APRÈS install.sql, une seule fois sur une installation neuve.
-- Les mots de passe des comptes fictifs sont stockés sous forme de hashes BCrypt.
-- ============================================================================

USE dentalsoftbd;

SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- Cabinet médical par défaut (requis par les comptes ci-dessous)
-- ----------------------------------------------------------------------------
INSERT INTO cabinet_medical (nom, email, adresse, telephone1, description)
SELECT 'YOU SMILE', 'contact@yousmile-dentalsoft.ma', 'Casablanca, Maroc', '+212 522 98 44 10',
       'Cabinet dentaire DentalSoft'
WHERE NOT EXISTS (SELECT 1 FROM cabinet_medical WHERE nom = 'YOU SMILE');

-- ----------------------------------------------------------------------------
-- Rôles
-- ----------------------------------------------------------------------------
INSERT INTO roles (code, libelle) VALUES
                                      ('ADMIN',      'Administrateur'),
                                      ('MEDECIN',    'Médecin'),
                                      ('SECRETAIRE', 'Secrétaire');

-- ----------------------------------------------------------------------------
-- Permissions par rôle (à ajuster selon la conception du groupe)
-- ----------------------------------------------------------------------------
INSERT INTO role_permissions (id_role, permission)
SELECT id_role, 'GERER_UTILISATEURS'  FROM roles WHERE code = 'ADMIN';
INSERT INTO role_permissions (id_role, permission)
SELECT id_role, 'GERER_ROLES'         FROM roles WHERE code = 'ADMIN';

INSERT INTO role_permissions (id_role, permission)
SELECT r.id_role, CONCAT(ressources.code, '_', actions.code)
FROM roles r
CROSS JOIN (
    SELECT 'UTILISATEURS' AS code UNION ALL SELECT 'ROLES'
    UNION ALL SELECT 'PATIENTS' UNION ALL SELECT 'DOSSIER_CLINIQUE'
    UNION ALL SELECT 'RDV' UNION ALL SELECT 'AGENDA'
    UNION ALL SELECT 'CONSULTATIONS' UNION ALL SELECT 'ORDONNANCES'
    UNION ALL SELECT 'CERTIFICATS' UNION ALL SELECT 'FACTURES'
    UNION ALL SELECT 'PAIEMENTS' UNION ALL SELECT 'CHARGES'
    UNION ALL SELECT 'CAISSE' UNION ALL SELECT 'DASHBOARD'
    UNION ALL SELECT 'REFERENTIELS' UNION ALL SELECT 'SAUVEGARDES'
    UNION ALL SELECT 'LOGS'
) ressources
CROSS JOIN (
    SELECT 'CONSULTER' AS code UNION ALL SELECT 'CREER'
    UNION ALL SELECT 'MODIFIER' UNION ALL SELECT 'SUPPRIMER'
    UNION ALL SELECT 'ARCHIVER' UNION ALL SELECT 'IMPRIMER'
) actions
WHERE
    (r.code = 'ADMIN' AND ressources.code IN
        ('UTILISATEURS', 'ROLES', 'REFERENTIELS', 'SAUVEGARDES', 'LOGS'))
    OR (r.code = 'SECRETAIRE' AND ressources.code IN
        ('PATIENTS', 'RDV', 'AGENDA', 'FACTURES', 'PAIEMENTS', 'CAISSE', 'DASHBOARD'))
    OR (r.code = 'MEDECIN' AND ressources.code IN
        ('PATIENTS', 'RDV', 'AGENDA', 'FACTURES', 'PAIEMENTS', 'CAISSE', 'DASHBOARD',
         'DOSSIER_CLINIQUE', 'CONSULTATIONS', 'ORDONNANCES', 'CERTIFICATS', 'CHARGES',
         'REFERENTIELS'));
INSERT INTO role_permissions (id_role, permission)
SELECT id_role, 'GERER_PATIENTS'      FROM roles WHERE code = 'MEDECIN';
INSERT INTO role_permissions (id_role, permission)
SELECT id_role, 'GERER_CONSULTATIONS' FROM roles WHERE code = 'MEDECIN';
INSERT INTO role_permissions (id_role, permission)
SELECT id_role, 'GERER_AGENDA'        FROM roles WHERE code = 'MEDECIN';

INSERT INTO role_permissions (id_role, permission)
SELECT id_role, 'GERER_PATIENTS'      FROM roles WHERE code = 'SECRETAIRE';
INSERT INTO role_permissions (id_role, permission)
SELECT id_role, 'GERER_AGENDA'        FROM roles WHERE code = 'SECRETAIRE';
INSERT INTO role_permissions (id_role, permission)
SELECT id_role, 'GERER_CAISSE'        FROM roles WHERE code = 'SECRETAIRE';

-- ----------------------------------------------------------------------------
-- Comptes fictifs (mots de passe de test : admin123 / medecin123 / secretaire123)
-- ----------------------------------------------------------------------------
INSERT INTO utilisateurs
    (nom, prenom, login, mot_de_passe, actif, id_role, cabinet_id, cin, specialite, num_cnss, commission)
SELECT 'Admin', 'DentalSoft', 'admin', '$2a$12$LZfTfpprkbidkhaYjUHfAu4TR4zEz0B1ItpLtzgnvybLz1csRgQCa', TRUE, r.id_role, c.id, 'AD123456', NULL, NULL, NULL
FROM cabinet_medical c CROSS JOIN roles r
WHERE c.nom = 'YOU SMILE' AND r.code = 'ADMIN';

INSERT INTO utilisateurs
    (nom, prenom, login, mot_de_passe, actif, id_role, cabinet_id, cin, specialite, num_cnss, commission)
SELECT 'Alami', 'Sara', 'dr.alami', '$2a$12$6SXijGnQ2QgXnzKCN1XSe.M4daxo4DoLe8bcxXLDL1a2MPxEOv7nK', TRUE, r.id_role, c.id, 'ME123456', 'Orthodontie', NULL, NULL
FROM cabinet_medical c CROSS JOIN roles r
WHERE c.nom = 'YOU SMILE' AND r.code = 'MEDECIN';

INSERT INTO utilisateurs
    (nom, prenom, login, mot_de_passe, actif, id_role, cabinet_id, cin, specialite, num_cnss, commission)
SELECT 'Bennani', 'Imane', 'secretaire', '$2a$12$R3aHMszyKy49gQ.HM8tZAOFTC26H7sKI3nGRADdWkOCUGXybEZJOW', TRUE, r.id_role, c.id, 'SE123456', NULL, '1234567', '5.00'
FROM cabinet_medical c CROSS JOIN roles r
WHERE c.nom = 'YOU SMILE' AND r.code = 'SECRETAIRE';
