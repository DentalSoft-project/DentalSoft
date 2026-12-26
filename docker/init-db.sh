#!/bin/bash
# Exécuté automatiquement UNE SEULE FOIS à la première création du volume.
# Installe le schéma complet puis les données fictives de développement.
set -e

run() {
  echo ">>> $1"
  mysql --default-character-set=utf8mb4 -uroot -p"$MYSQL_ROOT_PASSWORD" < "/db/$1"
}

for f in \
  schema/00_base_cabinet.sql schema/01_referentiels.sql schema/02_utilisateurs_roles.sql \
  schema/03_patients_dossiers.sql schema/04_agenda_rdv.sql schema/05_consultations_interventions.sql \
  schema/06_documents_medicaux.sql schema/07_factures.sql schema/08_paiements.sql \
  schema/09_caisse.sql schema/10_notifications.sql schema/11_vues_financieres.sql \
  schema/12_audit_sessions.sql schema/12_audit_sauvegarde.sql schema/12_lignes_facture.sql \
  schema/13_modules_cliniques.sql schema/14_messages_parametres.sql \
  schema/15_multi_cabinet_file_attente.sql \
  seed/dev_seed.sql seed/dev_catalogues_seed.sql seed/dev_demo_data.sql; do
  run "$f"
done
echo ">>> Base dentalsoftbd prête."
