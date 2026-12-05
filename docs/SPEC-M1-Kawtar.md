# Lot M1 : Utilisateurs, rôles, permissions + authentification (référente : Kawtar)

## Écrans
Connexion, Utilisateurs (+ modal création), Rôles et permissions, Profil. Vues : historique des connexions, sessions actives.

## Règles de gestion
- Login UNIQUE, CIN UNIQUE, email valide, au moins un rôle par utilisateur.
- Médecin : spécialité obligatoire. Secrétaire : numCNSS (unique) et commission.
- Compte inactif : connexion refusée, message générique (identique à mot de passe erroné).
- Le dernier Admin actif ne peut pas être désactivé ; un Admin ne peut pas se supprimer lui-même.
- Utilisateur lié à des consultations : désactivation, pas de suppression. Rôle utilisé : non supprimable.
- Suppression avec confirmation.
- 6 permissions par ressource : consulter, créer, modifier, supprimer, archiver, imprimer. Effet à la prochaine connexion.
- RG-02 : Médecin hérite des droits de la Secrétaire. L'Admin n'a aucun accès clinique.
- RG-03 : toute opération protégée exige une session valide ; session déconnectée = aucun service appelable.
- Session expirée après inactivité (15 min par défaut). Déconnexion : referme toutes les fenêtres protégées.
- Profil : coordonnées modifiables, login et rôle non modifiables, on ne peut pas changer ses propres droits.
- Tout utilisateur peut changer son mot de passe. Réinitialisation par l'Admin (nouveau hash).
- Actions sensibles tracées (journal d'audit) avec utilisateur et date.

## Matrice des droits
- Admin : comptes, rôles, sessions, logs, sauvegardes, paramètres autorisés.
- Secrétaire : patients (identité), RDV, facturation, paiements, situation financière, dashboard.
- Médecin : tout ce que fait la Secrétaire + dossier clinique, indisponibilités, consultations, actes, médicaments, ordonnances, certificats, charges, revenus/solde.

## Base de données
utilisateur (login unique, password_hash, actif, cin unique, + colonnes BaseEntity), role, utilisateur_role, staff/medecin/secretaire/admin, table de permissions, session_utilisateur, journal_audit. seed.sql 100 % fictif : 1 Admin, 1 Médecin, 1 Secrétaire.

## Navigation par rôle
- Admin : Utilisateurs, Rôles et permissions, Référentiels, Sauvegardes, Logs et audit, Sessions actives (pas de menu clinique).
- Secrétaire : Dashboard, Patients, RDV, Agenda, Caisse/Facturation.
- Médecin : idem Secrétaire + clinique.
- Barre du haut : rôle affiché. Accès non autorisé : refus + message.
