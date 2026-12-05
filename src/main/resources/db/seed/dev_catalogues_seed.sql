USE dentalsoftbd;

INSERT INTO assurance (libelle, taux_remboursement) VALUES
                                                        ('CNSS',            70.00),
                                                        ('CNOPS',           80.00),
                                                        ('AXA Assurance',   90.00),
                                                        ('Wafa Assurance',  85.00),
                                                        ('Sans assurance',   0.00);

INSERT INTO acte (libelle, categorie, prix_base) VALUES
                                                     ('Consultation simple', 'Consultation', 200.00),
                                                     ('Détartrage',          'Soins',        300.00),
                                                     ('Dévitalisation',      'Soins',        800.00),
                                                     ('Extraction dentaire', 'Chirurgie',    500.00),
                                                     ('Couronne céramique',  'Prothèse',    2500.00);

INSERT INTO medicament (nom, laboratoire, type, forme, remboursable, prix_unitaire, description) VALUES
                                                                                                     ('Paracétamol 1g',      'UPSA',   'Antalgique',         'Comprimé',       TRUE,  15.00, 'Douleurs légères à modérées'),
                                                                                                     ('Amoxicilline 500mg',  'GSK',    'Antibiotique',       'Gélule',         TRUE,  45.00, 'Infections bactériennes'),
                                                                                                     ('Ibuprofène 400mg',    'Mylan',  'Anti-inflammatoire', 'Comprimé',       TRUE,  25.00, 'Anti-inflammatoire non stéroïdien'),
                                                                                                     ('Chlorhexidine 0.12%', 'Gifrer', 'Antiseptique',       'Bain de bouche', FALSE, 60.00, 'Hygiène bucco-dentaire');

INSERT INTO antecedent (nom, categorie, niveau_risque) VALUES
                                                           ('Allergie à la pénicilline', 'Allergie',             'ELEVE'),
                                                           ('Diabète de type 2',         'Maladie chronique',    'MOYEN'),
                                                           ('Hypertension artérielle',   'Maladie chronique',    'MOYEN'),
                                                           ('Asthme',                    'Maladie respiratoire', 'FAIBLE'),
                                                           ('Aucun',                     'Général',              'FAIBLE');