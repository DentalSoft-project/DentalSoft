-- ============================================================================
-- dev_demo_data.sql
-- Données de démonstration réalistes (patients, dossiers, RDV, consultations,
-- interventions, ordonnances, sauvegarde, audit, messages internes) pour
-- peupler immédiatement les 3 tableaux de bord et tous les modules.
-- Idempotent : ne duplique pas les enregistrements si déjà présents.
-- ============================================================================

USE dentalsoftbd;

SET NAMES utf8mb4;

SET @id_admin = (SELECT id_utilisateur FROM utilisateurs WHERE login = 'admin' LIMIT 1);
SET @id_medecin = (SELECT id_utilisateur FROM utilisateurs WHERE login = 'dr.alami' LIMIT 1);
SET @id_sec = (SELECT id_utilisateur FROM utilisateurs WHERE login = 'secretaire' LIMIT 1);
SET @id_ass_cnss = (SELECT id FROM assurance ORDER BY id ASC LIMIT 1);
SET @id_ass_cnops = (SELECT id FROM assurance ORDER BY id ASC LIMIT 1 OFFSET 1);

-- 1. Patients de démonstration (noms issus des maquettes)
INSERT IGNORE INTO patient (nom, prenom, date_naissance, sexe, cin, telephone, email, adresse, id_assurance, archive, date_creation, cree_par) VALUES
    ('El Amrani',   'Salma',   '2002-04-14', 'F', 'DEMO-CIN01', '0661112233', 'salma.elamrani@email.ma',   'Casablanca, Maârif',     @id_ass_cnss,  FALSE, DATE_SUB(NOW(), INTERVAL 140 DAY), @id_sec),
    ('Berrada',     'Youssef', '1994-09-21', 'M', 'DEMO-CIN02', '0662223344', 'youssef.berrada@email.ma',  'Casablanca, Anfa',       @id_ass_cnops, FALSE, DATE_SUB(NOW(), INTERVAL 110 DAY), @id_sec),
    ('Chakir',      'Imane',   '1998-02-08', 'F', 'DEMO-CIN03', '0663334455', 'imane.chakir@email.ma',     'Casablanca, Gauthier',   @id_ass_cnss,  FALSE, DATE_SUB(NOW(), INTERVAL 85 DAY),  @id_sec),
    ('El Idrissi',  'Omar',    '1981-11-30', 'M', 'DEMO-CIN04', '0664445566', 'omar.elidrissi@email.ma',   'Casablanca, Bourgogne',  @id_ass_cnops, FALSE, DATE_SUB(NOW(), INTERVAL 60 DAY),  @id_sec),
    ('El Mansouri', 'Aya',     '2000-07-19', 'F', 'DEMO-CIN05', '0665556677', 'aya.elmansouri@email.ma',   'Casablanca, Racine',     @id_ass_cnss,  FALSE, DATE_SUB(NOW(), INTERVAL 30 DAY),  @id_sec),
    ('Benali',      'Rania',   '1996-05-03', 'F', 'DEMO-CIN06', '0666667788', 'rania.benali@email.ma',     'Casablanca, Californie', @id_ass_cnops, FALSE, DATE_SUB(NOW(), INTERVAL 12 DAY),  @id_sec),
    ('Ait Lahcen',  'Hassan',  '1988-01-25', 'M', 'DEMO-CIN07', '0667778899', 'hassan.aitlahcen@email.ma', 'Casablanca, Ain Diab',   @id_ass_cnss,  FALSE, DATE_SUB(NOW(), INTERVAL 3 DAY),   @id_sec);

-- 2. Dossiers médicaux associés (1 par patient)
INSERT IGNORE INTO dossier_medical (patient_id, observations_cliniques, cree_par)
SELECT p.id, 'Dossier initial créé — suivi dentaire régulier.', @id_medecin
FROM patient p
WHERE p.cin LIKE 'DEMO-CIN%';

SET @d1 = (SELECT d.id FROM dossier_medical d JOIN patient p ON p.id = d.patient_id WHERE p.cin = 'DEMO-CIN01' LIMIT 1);
SET @d2 = (SELECT d.id FROM dossier_medical d JOIN patient p ON p.id = d.patient_id WHERE p.cin = 'DEMO-CIN02' LIMIT 1);
SET @d3 = (SELECT d.id FROM dossier_medical d JOIN patient p ON p.id = d.patient_id WHERE p.cin = 'DEMO-CIN03' LIMIT 1);
SET @d4 = (SELECT d.id FROM dossier_medical d JOIN patient p ON p.id = d.patient_id WHERE p.cin = 'DEMO-CIN04' LIMIT 1);
SET @d5 = (SELECT d.id FROM dossier_medical d JOIN patient p ON p.id = d.patient_id WHERE p.cin = 'DEMO-CIN05' LIMIT 1);
SET @d6 = (SELECT d.id FROM dossier_medical d JOIN patient p ON p.id = d.patient_id WHERE p.cin = 'DEMO-CIN06' LIMIT 1);
SET @d7 = (SELECT d.id FROM dossier_medical d JOIN patient p ON p.id = d.patient_id WHERE p.cin = 'DEMO-CIN07' LIMIT 1);

-- 3. Rendez-vous (uniquement si aucun RDV démo n'existe déjà)
INSERT INTO rdv (dossier_id, medecin_id, debut, fin, motif, statut, cree_par)
SELECT * FROM (
    SELECT @d1 AS dossier_id, @id_medecin AS medecin_id,
           TIMESTAMP(CURDATE(), '09:30:00') AS debut, TIMESTAMP(CURDATE(), '10:00:00') AS fin,
           'Consultation de contrôle' AS motif, 'CONFIRME' AS statut, @id_sec AS cree_par
    UNION ALL SELECT @d2, @id_medecin, TIMESTAMP(CURDATE(), '10:15:00'), TIMESTAMP(CURDATE(), '11:00:00'), 'Suivi orthodontique', 'CONFIRME', @id_sec
    UNION ALL SELECT @d3, @id_medecin, TIMESTAMP(CURDATE(), '11:00:00'), TIMESTAMP(CURDATE(), '11:30:00'), 'Consultation générale', 'PLANIFIE', @id_sec
    UNION ALL SELECT @d4, @id_medecin, TIMESTAMP(CURDATE(), '14:00:00'), TIMESTAMP(CURDATE(), '14:45:00'), 'Contrôle post-traitement', 'CONFIRME', @id_sec
    UNION ALL SELECT @d5, @id_medecin, TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:45:00'), 'Détartrage complet', 'CONFIRME', @id_sec
    UNION ALL SELECT @d6, @id_medecin, TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 2 DAY), '11:00:00'), TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 2 DAY), '11:45:00'), 'Suivi carie molaire', 'PLANIFIE', @id_sec
    UNION ALL SELECT @d7, @id_medecin, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:45:00'), 'Bilan bucco-dentaire', 'TERMINE', @id_sec
    UNION ALL SELECT @d1, @id_medecin, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 35 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 35 DAY), '10:15:00'), 'Consultation initiale', 'TERMINE', @id_sec
    UNION ALL SELECT @d2, @id_medecin, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 65 DAY), '11:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 65 DAY), '11:45:00'), 'Pose appareil', 'TERMINE', @id_sec
    UNION ALL SELECT @d3, @id_medecin, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 95 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 95 DAY), '15:45:00'), 'Soin conservateur', 'TERMINE', @id_sec
) AS seed_rdv
WHERE @d1 IS NOT NULL AND @id_medecin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM rdv WHERE dossier_id = @d1 AND motif = 'Consultation de contrôle');

-- 4. Consultations cliniques & interventions (pour graphiques & donut)
INSERT INTO consultation_module (dossier_id, medecin_id, rdv_id, date_consultation, observation, statut)
SELECT * FROM (
    SELECT @d1 AS dossier_id, @id_medecin AS medecin_id, NULL AS rdv_id, DATE_SUB(NOW(), INTERVAL 90 DAY) AS date_consultation, 'Bilan initial complet', 'TERMINEE' AS statut
    UNION ALL SELECT @d2, @id_medecin, NULL, DATE_SUB(NOW(), INTERVAL 60 DAY), 'Suivi orthodontique trimestriel', 'TERMINEE'
    UNION ALL SELECT @d3, @id_medecin, NULL, DATE_SUB(NOW(), INTERVAL 30 DAY), 'Détartrage et polissage', 'TERMINEE'
    UNION ALL SELECT @d4, @id_medecin, NULL, DATE_SUB(NOW(), INTERVAL 10 DAY), 'Contrôle post-traitement', 'TERMINEE'
    UNION ALL SELECT @d7, @id_medecin, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY),  'Bilan et radiographie', 'TERMINEE'
    UNION ALL SELECT @d1, @id_medecin, NULL, NOW(),                           'Consultation du jour en cours', 'EN_COURS'
) AS seed_cons
WHERE @d1 IS NOT NULL AND @id_medecin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM consultation_module WHERE dossier_id = @d1 AND observation = 'Bilan initial complet');

SET @c1 = (SELECT id FROM consultation_module WHERE dossier_id = @d1 AND observation = 'Bilan initial complet' LIMIT 1);
SET @c2 = (SELECT id FROM consultation_module WHERE dossier_id = @d2 AND observation = 'Suivi orthodontique trimestriel' LIMIT 1);
SET @c3 = (SELECT id FROM consultation_module WHERE dossier_id = @d3 AND observation = 'Détartrage et polissage' LIMIT 1);
SET @c4 = (SELECT id FROM consultation_module WHERE dossier_id = @d4 AND observation = 'Contrôle post-traitement' LIMIT 1);
SET @c5 = (SELECT id FROM consultation_module WHERE dossier_id = @d7 AND observation = 'Bilan et radiographie' LIMIT 1);

SET @acte1 = (SELECT id FROM consultation_module_acte ORDER BY id ASC LIMIT 1);
SET @acte2 = (SELECT id FROM consultation_module_acte ORDER BY id ASC LIMIT 1 OFFSET 1);
SET @acte3 = (SELECT id FROM consultation_module_acte ORDER BY id ASC LIMIT 1 OFFSET 2);

INSERT INTO consultation_module_intervention (id_consultation, id_acte, libelle_acte_snapshot, dent, quantite, prix_unitaire)
SELECT * FROM (
    SELECT @c1 AS id_consultation, @acte1 AS id_acte, 'Consultation initiale' AS libelle, 'Générale' AS dent, 1 AS qte, 250.00 AS prix
    UNION ALL SELECT @c2, COALESCE(@acte2, @acte1), 'Détartrage complet', 'Arcade sup.', 1, 400.00
    UNION ALL SELECT @c3, COALESCE(@acte2, @acte1), 'Détartrage complet', 'Arcade inf.', 1, 400.00
    UNION ALL SELECT @c4, COALESCE(@acte3, @acte1), 'Soin conservateur', '26', 1, 550.00
    UNION ALL SELECT @c5, @acte1, 'Consultation de contrôle', 'Générale', 1, 250.00
) AS seed_inter
WHERE @c1 IS NOT NULL AND @acte1 IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM consultation_module_intervention WHERE id_consultation = @c1);

-- 5. Ordonnances de démonstration
INSERT INTO ordonnance_module (dossier_id, consultation_id, date_ordonnance, statut, cree_par)
SELECT * FROM (
    SELECT @d1 AS dossier_id, @c1 AS consultation_id, DATE_SUB(CURDATE(), INTERVAL 2 DAY) AS date_ordonnance, 'ACTIF' AS statut, @id_medecin AS cree_par
    UNION ALL SELECT @d3, @c3, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'ACTIF', @id_medecin
    UNION ALL SELECT @d4, @c4, CURDATE(), 'ACTIF', @id_medecin
) AS seed_ord
WHERE @c1 IS NOT NULL AND @c3 IS NOT NULL AND @c4 IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM ordonnance_module WHERE consultation_id = @c1);

-- 6. Sauvegarde initiale (pour la carte "Gestion du système")
INSERT INTO sauvegarde (nom_fichier, chemin_acces, taille_ko, date_creation, cree_par)
SELECT 'dentalsoft_backup_auto.sql', '/backups/dentalsoft_backup_auto.sql', 1420, DATE_SUB(NOW(), INTERVAL 2 HOUR), @id_admin
WHERE @id_admin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sauvegarde WHERE nom_fichier = 'dentalsoft_backup_auto.sql');

-- 7. Entrées d'activité récente (journal_audit)
INSERT INTO journal_audit (horodatage, utilisateur_id, action, ressource, detail)
SELECT * FROM (
    SELECT DATE_SUB(NOW(), INTERVAL 5 MINUTE)  AS horodatage, @id_sec     AS utilisateur_id, 'RDV_CREE'       AS action, 'RDV'          AS ressource, 'Nouveau rendez-vous réservé par Salma El Amrani' AS detail
    UNION ALL SELECT DATE_SUB(NOW(), INTERVAL 15 MINUTE), @id_sec,     'PATIENT_CREE',  'PATIENTS',    'Nouveau patient inscrit : Youssef Berrada'
    UNION ALL SELECT DATE_SUB(NOW(), INTERVAL 35 MINUTE), @id_medecin, 'ORDONNANCE',    'ORDONNANCES', 'Ordonnance ajoutée par Dr. Sara Alami'
    UNION ALL SELECT DATE_SUB(NOW(), INTERVAL 70 MINUTE), @id_admin,   'SAUVEGARDE',    'SAUVEGARDES', 'Sauvegarde automatique de la base effectuée'
) AS seed_audit
WHERE @id_admin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM journal_audit WHERE detail = 'Nouveau rendez-vous réservé par Salma El Amrani');

-- 8. Messages internes de démonstration (pour la messagerie + pastille compteur)
INSERT INTO message_interne (expediteur_id, destinataire_id, objet, contenu, lu, date_envoi)
SELECT * FROM (
    SELECT @id_sec     AS expediteur_id, @id_medecin AS destinataire_id, 'Patient Salma El Amrani arrivée' AS objet,
           'Bonjour Docteur, la patiente Salma El Amrani est installée en salle d''attente pour le RDV de 09:30.' AS contenu,
           FALSE AS lu, DATE_SUB(NOW(), INTERVAL 10 MINUTE) AS date_envoi
    UNION ALL SELECT @id_admin,   @id_medecin, 'Mise à jour du catalogue des actes',
           'Le nouveau catalogue des actes cliniques et médicaments est actif sur le poste.', FALSE, DATE_SUB(NOW(), INTERVAL 2 HOUR)
    UNION ALL SELECT @id_medecin, @id_sec,     'Ordonnance à imprimer pour Omar El Idrissi',
           'Merci de remettre l''ordonnance validée à M. Omar El Idrissi lors de son passage à l''accueil.', FALSE, DATE_SUB(NOW(), INTERVAL 25 MINUTE)
    UNION ALL SELECT @id_admin,   @id_sec,     'Rappel clôture de caisse',
           'Pensez à vérifier les factures impayées avant la clôture de la journée.', FALSE, DATE_SUB(NOW(), INTERVAL 3 HOUR)
    UNION ALL SELECT @id_sec,     @id_admin,   'Demande création compte stagiaire',
           'Bonjour, pouvons-nous créer un accès temporaire pour la nouvelle assistante la semaine prochaine ?', FALSE, DATE_SUB(NOW(), INTERVAL 40 MINUTE)
    UNION ALL SELECT @id_medecin, @id_admin,   'Sauvegarde confirmée',
           'Merci pour l''activation de la sauvegarde automatique sur Docker.', FALSE, DATE_SUB(NOW(), INTERVAL 4 HOUR)
) AS seed_msg
WHERE @id_admin IS NOT NULL AND @id_medecin IS NOT NULL AND @id_sec IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM message_interne WHERE objet = 'Patient Salma El Amrani arrivée');

-- ============================================================================
-- 9. Données financières de démonstration M6 (Consultations, SF, Factures,
--    Lignes de facture, Paiements, Charges) — idempotent
-- ============================================================================
SET @id_cabinet = (SELECT id FROM cabinet_medical ORDER BY id ASC LIMIT 1);
SET @id_acte_base = (SELECT id FROM acte ORDER BY id ASC LIMIT 1);

-- Consultations M5 terminées (support des factures FK consultation_id)
INSERT INTO consultation (dossier_id, medecin_id, rdv_id, date_consultation, observation, statut, cree_par)
SELECT * FROM (
    SELECT @d1 AS dossier_id, @id_medecin AS medecin_id, NULL AS rdv_id, DATE_SUB(NOW(), INTERVAL 6 DAY) AS date_consultation, 'DEMO-FIN-001 : Consultation et détartrage', 'TERMINEE' AS statut, @id_medecin AS cree_par
    UNION ALL SELECT @d2, @id_medecin, NULL, DATE_SUB(NOW(), INTERVAL 4 DAY), 'DEMO-FIN-002 : Suivi orthodontique', 'TERMINEE', @id_medecin
    UNION ALL SELECT @d3, @id_medecin, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), 'DEMO-FIN-003 : Soin conservateur molaire', 'TERMINEE', @id_medecin
    UNION ALL SELECT @d4, @id_medecin, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), 'DEMO-FIN-004 : Pose couronne céramique', 'TERMINEE', @id_medecin
) AS seed_fin_cons
WHERE @d1 IS NOT NULL AND @d2 IS NOT NULL AND @d3 IS NOT NULL AND @d4 IS NOT NULL AND @id_medecin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM consultation WHERE observation LIKE 'DEMO-FIN-001%');

SET @fc1 = (SELECT id FROM consultation WHERE observation LIKE 'DEMO-FIN-001%' LIMIT 1);
SET @fc2 = (SELECT id FROM consultation WHERE observation LIKE 'DEMO-FIN-002%' LIMIT 1);
SET @fc3 = (SELECT id FROM consultation WHERE observation LIKE 'DEMO-FIN-003%' LIMIT 1);
SET @fc4 = (SELECT id FROM consultation WHERE observation LIKE 'DEMO-FIN-004%' LIMIT 1);

-- Interventions associées
INSERT INTO intervention (consultation_id, acte_id, libelle_acte_snapshot, dent, quantite, prix_unitaire, cree_par)
SELECT * FROM (
    SELECT @fc1 AS consultation_id, @id_acte_base AS acte_id, 'Consultation initiale' AS libelle, 'Générale' AS dent, 1 AS qte, 250.00 AS prix, @id_medecin AS cree_par
    UNION ALL SELECT @fc1, @id_acte_base, 'Détartrage complet', 'Arcades', 1, 700.00, @id_medecin
    UNION ALL SELECT @fc2, @id_acte_base, 'Suivi orthodontique', 'Arcades', 1, 1200.00, @id_medecin
    UNION ALL SELECT @fc3, @id_acte_base, 'Soin conservateur', '26', 1, 650.00, @id_medecin
    UNION ALL SELECT @fc4, @id_acte_base, 'Couronne céramique', '16', 1, 1400.00, @id_medecin
) AS seed_fin_inter
WHERE @fc1 IS NOT NULL AND @id_acte_base IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM intervention WHERE consultation_id = @fc1);

-- Situations financières (1 par dossier, credit = total_actes - total_paye)
INSERT IGNORE INTO situation_financiere (id_dossier, total_actes, total_paye, credit, statut, en_promo, cree_par) VALUES
    (@d1,  950.00,  950.00,   0.00, 'SOLDEE',   'NON', @id_sec),
    (@d2, 1200.00,  400.00, 800.00, 'EN_COURS', 'NON', @id_sec),
    (@d3,  650.00,    0.00, 650.00, 'IMPAYEE',  'NON', @id_sec),
    (@d4, 1400.00, 1400.00,   0.00, 'SOLDEE',   'OUI', @id_sec);

SET @sf1 = (SELECT id FROM situation_financiere WHERE id_dossier = @d1 LIMIT 1);
SET @sf2 = (SELECT id FROM situation_financiere WHERE id_dossier = @d2 LIMIT 1);
SET @sf3 = (SELECT id FROM situation_financiere WHERE id_dossier = @d3 LIMIT 1);
SET @sf4 = (SELECT id FROM situation_financiere WHERE id_dossier = @d4 LIMIT 1);

-- Factures validées du mois en cours
INSERT IGNORE INTO facture (consultation_id, id_sf, numero, date_facture, total, statut, cree_par) VALUES
    (@fc1, @sf1, 'FAC-2026-001', DATE_SUB(NOW(), INTERVAL 6 DAY),  950.00, 'VALIDEE', @id_sec),
    (@fc2, @sf2, 'FAC-2026-002', DATE_SUB(NOW(), INTERVAL 4 DAY), 1200.00, 'VALIDEE', @id_sec),
    (@fc3, @sf3, 'FAC-2026-003', DATE_SUB(NOW(), INTERVAL 2 DAY),  650.00, 'VALIDEE', @id_sec),
    (@fc4, @sf4, 'FAC-2026-004', DATE_SUB(NOW(), INTERVAL 1 DAY), 1400.00, 'VALIDEE', @id_sec);

SET @f1 = (SELECT id FROM facture WHERE numero = 'FAC-2026-001' LIMIT 1);
SET @f2 = (SELECT id FROM facture WHERE numero = 'FAC-2026-002' LIMIT 1);
SET @f3 = (SELECT id FROM facture WHERE numero = 'FAC-2026-003' LIMIT 1);
SET @f4 = (SELECT id FROM facture WHERE numero = 'FAC-2026-004' LIMIT 1);

-- Lignes de facture figées
INSERT IGNORE INTO ligne_facture (facture_id, position, libelle_acte_snapshot, quantite, prix_unitaire, cree_par) VALUES
    (@f1, 1, 'Consultation initiale', 1,  250.00, @id_sec),
    (@f1, 2, 'Détartrage complet',    1,  700.00, @id_sec),
    (@f2, 1, 'Suivi orthodontique',   1, 1200.00, @id_sec),
    (@f3, 1, 'Soin conservateur',     1,  650.00, @id_sec),
    (@f4, 1, 'Couronne céramique',    1, 1400.00, @id_sec);

-- Paiements encaissés (Total recettes = 2 750,00 MAD ; Impayés = 2 pour 1 450,00 MAD)
INSERT IGNORE INTO paiement (facture_id, auteur_id, reference, date_paiement, montant, mode, cree_par) VALUES
    (@f1, @id_sec, '11111111-1111-4111-8111-111111111101', DATE_SUB(NOW(), INTERVAL 6 DAY),  950.00, 'CARTE',    @id_sec),
    (@f2, @id_sec, '11111111-1111-4111-8111-111111111102', DATE_SUB(NOW(), INTERVAL 3 DAY),  400.00, 'ESPECES',  @id_sec),
    (@f4, @id_sec, '11111111-1111-4111-8111-111111111104', DATE_SUB(NOW(), INTERVAL 1 DAY), 1400.00, 'VIREMENT', @id_sec);

-- ============================================================================
-- 10. Multi-cabinet, multi-secrétaires et File d'attente du jour (CURDATE())
-- ============================================================================
UPDATE patient SET cabinet_id = COALESCE(@id_cabinet, 1) WHERE cabinet_id IS NULL;

INSERT IGNORE INTO medecin_secretaire (medecin_id, secretaire_id)
SELECT m.id_utilisateur, s.id_utilisateur
FROM utilisateurs m
JOIN roles rm ON rm.id_role = m.id_role AND rm.code = 'MEDECIN'
JOIN utilisateurs s ON COALESCE(s.cabinet_id, 1) = COALESCE(m.cabinet_id, 1)
JOIN roles rs ON rs.id_role = s.id_role AND rs.code = 'SECRETAIRE';

INSERT INTO rdv (dossier_id, medecin_id, debut, fin, motif, statut, salle, arrivee_at, cree_par)
SELECT * FROM (
    SELECT @d1 AS dossier_id, @id_medecin AS medecin_id, TIMESTAMP(CURDATE(), '09:00:00') AS debut, TIMESTAMP(CURDATE(), '09:30:00') AS fin, 'Contrôle post-soin' AS motif, 'CLOTURE' AS statut, 'Salle 1' AS salle, TIMESTAMP(CURDATE(), '08:52:00') AS arrivee_at, @id_sec AS cree_par
    UNION ALL SELECT @d2, @id_medecin, TIMESTAMP(CURDATE(), '10:00:00'), TIMESTAMP(CURDATE(), '10:45:00'), 'Traitement carie molaire', 'EN_CONSULTATION', 'Salle 1', TIMESTAMP(CURDATE(), '09:50:00'), @id_sec
    UNION ALL SELECT @d3, @id_medecin, TIMESTAMP(CURDATE(), '11:00:00'), TIMESTAMP(CURDATE(), '11:30:00'), 'Détartrage complet', 'APPELE', 'Salle 2', DATE_SUB(NOW(), INTERVAL 12 MINUTE), @id_sec
    UNION ALL SELECT @d4, @id_medecin, TIMESTAMP(CURDATE(), '11:30:00'), TIMESTAMP(CURDATE(), '12:00:00'), 'Pose couronne céramique', 'EN_ATTENTE', 'Salle 1', DATE_SUB(NOW(), INTERVAL 6 MINUTE), @id_sec
) AS seed_file_jour
WHERE @d1 IS NOT NULL AND @d2 IS NOT NULL AND @d3 IS NOT NULL AND @d4 IS NOT NULL AND @id_medecin IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM rdv WHERE DATE(debut) = CURDATE());
