package ma.dentalsoft.domain;

/** Un droit atomique défini par une ressource et une action. */
public enum Permission {
    UTILISATEURS_CONSULTER(Ressource.UTILISATEURS, Action.CONSULTER),
    UTILISATEURS_CREER(Ressource.UTILISATEURS, Action.CREER),
    UTILISATEURS_MODIFIER(Ressource.UTILISATEURS, Action.MODIFIER),
    UTILISATEURS_SUPPRIMER(Ressource.UTILISATEURS, Action.SUPPRIMER),
    UTILISATEURS_ARCHIVER(Ressource.UTILISATEURS, Action.ARCHIVER),
    UTILISATEURS_IMPRIMER(Ressource.UTILISATEURS, Action.IMPRIMER),
    ROLES_CONSULTER(Ressource.ROLES, Action.CONSULTER),
    ROLES_CREER(Ressource.ROLES, Action.CREER),
    ROLES_MODIFIER(Ressource.ROLES, Action.MODIFIER),
    ROLES_SUPPRIMER(Ressource.ROLES, Action.SUPPRIMER),
    ROLES_ARCHIVER(Ressource.ROLES, Action.ARCHIVER),
    ROLES_IMPRIMER(Ressource.ROLES, Action.IMPRIMER),
    PATIENTS_CONSULTER(Ressource.PATIENTS, Action.CONSULTER),
    PATIENTS_CREER(Ressource.PATIENTS, Action.CREER),
    PATIENTS_MODIFIER(Ressource.PATIENTS, Action.MODIFIER),
    PATIENTS_SUPPRIMER(Ressource.PATIENTS, Action.SUPPRIMER),
    PATIENTS_ARCHIVER(Ressource.PATIENTS, Action.ARCHIVER),
    PATIENTS_IMPRIMER(Ressource.PATIENTS, Action.IMPRIMER),
    DOSSIER_CLINIQUE_CONSULTER(Ressource.DOSSIER_CLINIQUE, Action.CONSULTER),
    DOSSIER_CLINIQUE_CREER(Ressource.DOSSIER_CLINIQUE, Action.CREER),
    DOSSIER_CLINIQUE_MODIFIER(Ressource.DOSSIER_CLINIQUE, Action.MODIFIER),
    DOSSIER_CLINIQUE_SUPPRIMER(Ressource.DOSSIER_CLINIQUE, Action.SUPPRIMER),
    DOSSIER_CLINIQUE_ARCHIVER(Ressource.DOSSIER_CLINIQUE, Action.ARCHIVER),
    DOSSIER_CLINIQUE_IMPRIMER(Ressource.DOSSIER_CLINIQUE, Action.IMPRIMER),
    RDV_CONSULTER(Ressource.RDV, Action.CONSULTER),
    RDV_CREER(Ressource.RDV, Action.CREER),
    RDV_MODIFIER(Ressource.RDV, Action.MODIFIER),
    RDV_SUPPRIMER(Ressource.RDV, Action.SUPPRIMER),
    RDV_ARCHIVER(Ressource.RDV, Action.ARCHIVER),
    RDV_IMPRIMER(Ressource.RDV, Action.IMPRIMER),
    AGENDA_CONSULTER(Ressource.AGENDA, Action.CONSULTER),
    AGENDA_CREER(Ressource.AGENDA, Action.CREER),
    AGENDA_MODIFIER(Ressource.AGENDA, Action.MODIFIER),
    AGENDA_SUPPRIMER(Ressource.AGENDA, Action.SUPPRIMER),
    AGENDA_ARCHIVER(Ressource.AGENDA, Action.ARCHIVER),
    AGENDA_IMPRIMER(Ressource.AGENDA, Action.IMPRIMER),
    CONSULTATIONS_CONSULTER(Ressource.CONSULTATIONS, Action.CONSULTER),
    CONSULTATIONS_CREER(Ressource.CONSULTATIONS, Action.CREER),
    CONSULTATIONS_MODIFIER(Ressource.CONSULTATIONS, Action.MODIFIER),
    CONSULTATIONS_SUPPRIMER(Ressource.CONSULTATIONS, Action.SUPPRIMER),
    CONSULTATIONS_ARCHIVER(Ressource.CONSULTATIONS, Action.ARCHIVER),
    CONSULTATIONS_IMPRIMER(Ressource.CONSULTATIONS, Action.IMPRIMER),
    ORDONNANCES_CONSULTER(Ressource.ORDONNANCES, Action.CONSULTER),
    ORDONNANCES_CREER(Ressource.ORDONNANCES, Action.CREER),
    ORDONNANCES_MODIFIER(Ressource.ORDONNANCES, Action.MODIFIER),
    ORDONNANCES_SUPPRIMER(Ressource.ORDONNANCES, Action.SUPPRIMER),
    ORDONNANCES_ARCHIVER(Ressource.ORDONNANCES, Action.ARCHIVER),
    ORDONNANCES_IMPRIMER(Ressource.ORDONNANCES, Action.IMPRIMER),
    CERTIFICATS_CONSULTER(Ressource.CERTIFICATS, Action.CONSULTER),
    CERTIFICATS_CREER(Ressource.CERTIFICATS, Action.CREER),
    CERTIFICATS_MODIFIER(Ressource.CERTIFICATS, Action.MODIFIER),
    CERTIFICATS_SUPPRIMER(Ressource.CERTIFICATS, Action.SUPPRIMER),
    CERTIFICATS_ARCHIVER(Ressource.CERTIFICATS, Action.ARCHIVER),
    CERTIFICATS_IMPRIMER(Ressource.CERTIFICATS, Action.IMPRIMER),
    FACTURES_CONSULTER(Ressource.FACTURES, Action.CONSULTER),
    FACTURES_CREER(Ressource.FACTURES, Action.CREER),
    FACTURES_MODIFIER(Ressource.FACTURES, Action.MODIFIER),
    FACTURES_SUPPRIMER(Ressource.FACTURES, Action.SUPPRIMER),
    FACTURES_ARCHIVER(Ressource.FACTURES, Action.ARCHIVER),
    FACTURES_IMPRIMER(Ressource.FACTURES, Action.IMPRIMER),
    PAIEMENTS_CONSULTER(Ressource.PAIEMENTS, Action.CONSULTER),
    PAIEMENTS_CREER(Ressource.PAIEMENTS, Action.CREER),
    PAIEMENTS_MODIFIER(Ressource.PAIEMENTS, Action.MODIFIER),
    PAIEMENTS_SUPPRIMER(Ressource.PAIEMENTS, Action.SUPPRIMER),
    PAIEMENTS_ARCHIVER(Ressource.PAIEMENTS, Action.ARCHIVER),
    PAIEMENTS_IMPRIMER(Ressource.PAIEMENTS, Action.IMPRIMER),
    CHARGES_CONSULTER(Ressource.CHARGES, Action.CONSULTER),
    CHARGES_CREER(Ressource.CHARGES, Action.CREER),
    CHARGES_MODIFIER(Ressource.CHARGES, Action.MODIFIER),
    CHARGES_SUPPRIMER(Ressource.CHARGES, Action.SUPPRIMER),
    CHARGES_ARCHIVER(Ressource.CHARGES, Action.ARCHIVER),
    CHARGES_IMPRIMER(Ressource.CHARGES, Action.IMPRIMER),
    CAISSE_CONSULTER(Ressource.CAISSE, Action.CONSULTER),
    CAISSE_CREER(Ressource.CAISSE, Action.CREER),
    CAISSE_MODIFIER(Ressource.CAISSE, Action.MODIFIER),
    CAISSE_SUPPRIMER(Ressource.CAISSE, Action.SUPPRIMER),
    CAISSE_ARCHIVER(Ressource.CAISSE, Action.ARCHIVER),
    CAISSE_IMPRIMER(Ressource.CAISSE, Action.IMPRIMER),
    DASHBOARD_CONSULTER(Ressource.DASHBOARD, Action.CONSULTER),
    DASHBOARD_CREER(Ressource.DASHBOARD, Action.CREER),
    DASHBOARD_MODIFIER(Ressource.DASHBOARD, Action.MODIFIER),
    DASHBOARD_SUPPRIMER(Ressource.DASHBOARD, Action.SUPPRIMER),
    DASHBOARD_ARCHIVER(Ressource.DASHBOARD, Action.ARCHIVER),
    DASHBOARD_IMPRIMER(Ressource.DASHBOARD, Action.IMPRIMER),
    REFERENTIELS_CONSULTER(Ressource.REFERENTIELS, Action.CONSULTER),
    REFERENTIELS_CREER(Ressource.REFERENTIELS, Action.CREER),
    REFERENTIELS_MODIFIER(Ressource.REFERENTIELS, Action.MODIFIER),
    REFERENTIELS_SUPPRIMER(Ressource.REFERENTIELS, Action.SUPPRIMER),
    REFERENTIELS_ARCHIVER(Ressource.REFERENTIELS, Action.ARCHIVER),
    REFERENTIELS_IMPRIMER(Ressource.REFERENTIELS, Action.IMPRIMER),
    SAUVEGARDES_CONSULTER(Ressource.SAUVEGARDES, Action.CONSULTER),
    SAUVEGARDES_CREER(Ressource.SAUVEGARDES, Action.CREER),
    SAUVEGARDES_MODIFIER(Ressource.SAUVEGARDES, Action.MODIFIER),
    SAUVEGARDES_SUPPRIMER(Ressource.SAUVEGARDES, Action.SUPPRIMER),
    SAUVEGARDES_ARCHIVER(Ressource.SAUVEGARDES, Action.ARCHIVER),
    SAUVEGARDES_IMPRIMER(Ressource.SAUVEGARDES, Action.IMPRIMER),
    LOGS_CONSULTER(Ressource.LOGS, Action.CONSULTER),
    LOGS_CREER(Ressource.LOGS, Action.CREER),
    LOGS_MODIFIER(Ressource.LOGS, Action.MODIFIER),
    LOGS_SUPPRIMER(Ressource.LOGS, Action.SUPPRIMER),
    LOGS_ARCHIVER(Ressource.LOGS, Action.ARCHIVER),
    LOGS_IMPRIMER(Ressource.LOGS, Action.IMPRIMER);

    public enum Action {
        CONSULTER, CREER, MODIFIER, SUPPRIMER, ARCHIVER, IMPRIMER
    }

    public enum Ressource {
        UTILISATEURS,
        ROLES,
        PATIENTS,
        DOSSIER_CLINIQUE,
        RDV,
        AGENDA,
        CONSULTATIONS,
        ORDONNANCES,
        CERTIFICATS,
        FACTURES,
        PAIEMENTS,
        CHARGES,
        CAISSE,
        DASHBOARD,
        REFERENTIELS,
        SAUVEGARDES,
        LOGS
    }

    private final Ressource ressource;
    private final Action action;

    Permission(Ressource ressource, Action action) {
        this.ressource = ressource;
        this.action = action;
    }

    public Ressource getRessource() {
        return ressource;
    }

    public Action getAction() {
        return action;
    }

    public String getLibelle() {
        return libelleRessource() + " — " + libelleAction();
    }

    private String libelleRessource() {
        return switch (ressource) {
            case UTILISATEURS -> "Utilisateurs";
            case ROLES -> "Rôles";
            case PATIENTS -> "Patients";
            case DOSSIER_CLINIQUE -> "Dossier clinique";
            case RDV -> "Rendez-vous";
            case AGENDA -> "Agenda";
            case CONSULTATIONS -> "Consultations";
            case ORDONNANCES -> "Ordonnances";
            case CERTIFICATS -> "Certificats";
            case FACTURES -> "Factures";
            case PAIEMENTS -> "Paiements";
            case CHARGES -> "Charges";
            case CAISSE -> "Caisse";
            case DASHBOARD -> "Tableau de bord";
            case REFERENTIELS -> "Référentiels";
            case SAUVEGARDES -> "Sauvegardes";
            case LOGS -> "Journaux";
        };
    }

    private String libelleAction() {
        return switch (action) {
            case CONSULTER -> "Consulter";
            case CREER -> "Créer";
            case MODIFIER -> "Modifier";
            case SUPPRIMER -> "Supprimer";
            case ARCHIVER -> "Archiver";
            case IMPRIMER -> "Imprimer";
        };
    }

    public static Permission fromCode(String code) {
        if (code == null) {
            return null;
        }
        return switch (code) {
            case "GERER_UTILISATEURS" -> GERER_UTILISATEURS;
            case "GERER_ROLES" -> GERER_ROLES;
            case "GERER_PATIENTS" -> GERER_PATIENTS;
            case "GERER_AGENDA" -> GERER_AGENDA;
            case "GERER_CONSULTATIONS" -> GERER_CONSULTATIONS;
            case "GERER_CAISSE" -> GERER_CAISSE;
            default -> {
                try {
                    yield Permission.valueOf(code);
                } catch (IllegalArgumentException e) {
                    yield null;
                }
            }
        };
    }

    @Deprecated
    public static final Permission GERER_UTILISATEURS = UTILISATEURS_CONSULTER;
    @Deprecated
    public static final Permission GERER_ROLES = ROLES_CONSULTER;
    @Deprecated
    public static final Permission GERER_PATIENTS = PATIENTS_CONSULTER;
    @Deprecated
    public static final Permission GERER_AGENDA = AGENDA_CONSULTER;
    @Deprecated
    public static final Permission GERER_CONSULTATIONS = CONSULTATIONS_CONSULTER;
    @Deprecated
    public static final Permission GERER_CAISSE = CAISSE_CONSULTER;
}
