package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.repository.api.ActeCatalogueRepository;
import ma.dentalsoft.repository.api.ConsultationModuleRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcActeCatalogueRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcConsultationModuleRepository;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.session.SessionManager;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Service du module consultation. Les dossiers, médecins et rendez-vous restent des références externes.
 */
public class ConsultationServiceImpl implements ConsultationService {

    private final ConsultationModuleRepository consultations;
    private final ActeCatalogueRepository actes;

    public ConsultationServiceImpl() {
        this(new JdbcConsultationModuleRepository(), new JdbcActeCatalogueRepository());
    }

    public ConsultationServiceImpl(
            ConsultationModuleRepository consultations,
            ActeCatalogueRepository actes
    ) {
        this.consultations = consultations;
        this.actes = actes;
    }

    // =========================================================================
    // US-M5-01 : Démarrer une consultation
    // =========================================================================
    @Override
    public Consultation demarrerConsultation(Long dossierId, Long medecinId, Long rdvId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_CREER);
        verifierIdentifiant(dossierId, "dossier");
        verifierIdentifiant(medecinId, "médecin");
        if (!medecinId.equals(medecinConnecteId())) {
            throw new SecurityException("Le médecin de la consultation doit correspondre à la session active.");
        }
        if (rdvId != null) {
            verifierIdentifiant(rdvId, "rendez-vous");
            if (consultations.trouverParRdv(rdvId).isPresent()) {
                throw new IllegalStateException("Erreur RG-06 : Ce rendez-vous a déjà une consultation associée.");
            }
            Optional<String> statutRdv = consultations.trouverStatutRdv(rdvId);
            if (statutRdv.isPresent()) {
                String code = statutRdv.get().trim().toUpperCase();
                if (!"CONFIRME".equals(code)
                        && !"EN_ATTENTE".equals(code)
                        && !"APPELE".equals(code)
                        && !"EN_CONSULTATION".equals(code)) {
                    throw new IllegalStateException(
                            "Le rendez-vous #" + rdvId + " n'est pas confirmé (statut actuel : "
                                    + statutRdv.get() + "). Confirmez ou appelez le patient avant de démarrer la consultation.");
                }
            }
        }

        return consultations.inserer(new Consultation(dossierId, medecinId, rdvId));
    }

    @Override
    public Consultation trouverConsultation(Long consultationId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_CONSULTER);
        verifierIdentifiant(consultationId, "consultation");
        return trouverConsultationObligatoire(consultationId);
    }

    @Override
    public List<Consultation> listerConsultationsDossier(Long dossierId) throws SQLException {
        SessionManager session = SessionManager.getInstance();
        if (!session.peut(Permission.CONSULTATIONS_CONSULTER)
                && !(session.aLeRole(ma.dentalsoft.domain.Role.SECRETAIRE)
                && session.peut(Permission.PATIENTS_CONSULTER))) {
            verifierPermission(Permission.CONSULTATIONS_CONSULTER);
        }
        verifierIdentifiant(dossierId, "dossier");
        Long medecinConnecte = medecinConnecteId();
        return consultations.listerParDossier(dossierId).stream()
                .filter(consultation -> medecinConnecte == null
                        || medecinConnecte.equals(consultation.getMedecinId()))
                .toList();
    }

    @Override
    public List<Intervention> listerInterventions(Long consultationId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_CONSULTER);
        Consultation consultation = trouverConsultation(consultationId);
        return consultations.listerInterventions(consultation.getId());
    }

    // =========================================================================
    // US-M5-03 : Ajouter une intervention (Acte effectué)
    // =========================================================================
    @Override
    public Intervention ajouterIntervention(Long consultationId, Long acteId, String dent, int quantite)
            throws SQLException {
        return ajouterIntervention(consultationId, acteId, dent, quantite, null);
    }

    @Override
    public Intervention ajouterIntervention(
            Long consultationId, Long acteId, String dent, int quantite, BigDecimal prixUnitaire)
            throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_MODIFIER);
        verifierIdentifiant(consultationId, "consultation");
        verifierIdentifiant(acteId, "acte");
        if (quantite <= 0) {
            throw new IllegalArgumentException("Erreur RG-07 : La quantité doit être strictement supérieure à 0.");
        }
        Consultation consultation = trouverConsultationObligatoire(consultationId);
        if (!"EN_COURS".equals(consultation.getStatut())) {
            throw new IllegalStateException(
                    "Impossible d'ajouter un acte : la consultation est " + consultation.getStatut() + ".");
        }
        Acte acte = actes.trouverParId(acteId)
                .orElseThrow(() -> new IllegalArgumentException("Acte introuvable dans le catalogue : " + acteId));
        if (!acte.isActif()) {
            throw new IllegalStateException("Cet acte est archivé et ne peut pas être ajouté.");
        }
        BigDecimal prixApplique = prixUnitaire == null ? acte.getPrix() : validerPrixApplique(prixUnitaire);
        Intervention intervention = new Intervention(
                consultationId, acteId, acte.getLibelle(), normaliserDent(dent), quantite, prixApplique
        );
        return consultations.insererIntervention(intervention);
    }

    @Override
    public Intervention modifierIntervention(Long consultationId, Long interventionId, String dent, int quantite)
            throws SQLException {
        return modifierIntervention(consultationId, interventionId, dent, quantite, null);
    }

    @Override
    public Intervention modifierIntervention(
            Long consultationId, Long interventionId, String dent, int quantite, BigDecimal prixUnitaire)
            throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_MODIFIER);
        verifierIdentifiant(consultationId, "consultation");
        verifierIdentifiant(interventionId, "intervention");
        if (quantite <= 0) {
            throw new IllegalArgumentException("Erreur RG-07 : La quantité doit être strictement supérieure à 0.");
        }
        BigDecimal prixValide = prixUnitaire == null ? null : validerPrixApplique(prixUnitaire);
        Consultation consultation = trouverConsultationObligatoire(consultationId);
        if (!"EN_COURS".equals(consultation.getStatut())) {
            throw new IllegalStateException(
                    "Impossible de modifier un acte : la consultation est " + consultation.getStatut() + ".");
        }
        return consultations.modifierIntervention(
                consultationId, interventionId, normaliserDent(dent), quantite, prixValide);
    }

    private BigDecimal validerPrixApplique(BigDecimal prix) {
        if (prix.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Erreur RG-08 : Le prix appliqué doit être positif ou nul.");
        }
        BigDecimal normalise = prix.stripTrailingZeros();
        if (normalise.scale() > 2) {
            throw new IllegalArgumentException("Erreur RG-08 : Le prix appliqué ne peut pas dépasser deux décimales.");
        }
        return prix.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @Override
    public void supprimerIntervention(Long consultationId, Long interventionId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_MODIFIER);
        verifierIdentifiant(consultationId, "consultation");
        verifierIdentifiant(interventionId, "intervention");
        Consultation consultation = trouverConsultationObligatoire(consultationId);
        if (!"EN_COURS".equals(consultation.getStatut())) {
            throw new IllegalStateException(
                    "Impossible de supprimer un acte : la consultation est " + consultation.getStatut() + ".");
        }
        consultations.supprimerIntervention(consultationId, interventionId);
    }

    // =========================================================================
    // US-M5-04 : Récapitulatif (Calcul du total)
    // =========================================================================
    @Override
    public BigDecimal calculerTotalConsultation(Long consultationId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_CONSULTER);
        verifierIdentifiant(consultationId, "consultation");
        trouverConsultationObligatoire(consultationId);
        return consultations.calculerTotal(consultationId);
    }

    @Override
    public Consultation enregistrerObservation(Long consultationId, String observation) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_MODIFIER);
        verifierIdentifiant(consultationId, "consultation");
        Consultation consultation = trouverConsultationObligatoire(consultationId);
        if (!"EN_COURS".equals(consultation.getStatut()) && !"SUSPENDUE".equals(consultation.getStatut())) {
            throw new IllegalStateException("L'observation d'une consultation terminée ou annulée est verrouillée.");
        }
        return consultations.enregistrerObservation(
                consultationId, observation == null ? "" : observation.trim()
        );
    }

    @Override
    public Consultation suspendreConsultation(Long consultationId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_MODIFIER);
        Consultation consultation = trouverConsultation(consultationId);
        if (!"EN_COURS".equals(consultation.getStatut())) {
            throw new IllegalStateException("Seule une consultation en cours peut être suspendue.");
        }
        return consultations.changerStatut(consultationId, "SUSPENDUE", "EN_COURS");
    }

    @Override
    public Consultation reprendreConsultation(Long consultationId, Long prochainRdvId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_MODIFIER);
        verifierIdentifiant(consultationId, "consultation");
        Consultation consultation = trouverConsultationObligatoire(consultationId);
        if (!"SUSPENDUE".equals(consultation.getStatut())) {
            throw new IllegalStateException("La consultation n'est pas suspendue.");
        }
        if (prochainRdvId == null) {
            return consultations.changerStatut(consultationId, "EN_COURS", "SUSPENDUE");
        }
        verifierIdentifiant(prochainRdvId, "prochain rendez-vous");
        Optional<Consultation> autre = consultations.trouverParRdv(prochainRdvId);
        if (autre.isPresent() && !autre.get().getId().equals(consultationId)) {
            throw new IllegalStateException("Ce rendez-vous est déjà associé à une autre consultation.");
        }
        return consultations.reprendre(consultationId, prochainRdvId);
    }

    @Override
    public Consultation terminerConsultation(Long consultationId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_MODIFIER);
        Consultation consultation = trouverConsultation(consultationId);
        if (!"EN_COURS".equals(consultation.getStatut())) {
            throw new IllegalStateException("Seule une consultation en cours peut être terminée.");
        }
        return consultations.changerStatut(consultationId, "TERMINEE", "EN_COURS");
    }

    @Override
    public Consultation annulerConsultation(Long consultationId) throws SQLException {
        verifierPermission(Permission.CONSULTATIONS_MODIFIER);
        Consultation consultation = trouverConsultation(consultationId);
        if (!"EN_COURS".equals(consultation.getStatut()) && !"SUSPENDUE".equals(consultation.getStatut())) {
            throw new IllegalStateException("Seule une consultation en cours ou suspendue peut être annulée.");
        }
        return consultations.changerStatut(consultationId, "ANNULEE", "EN_COURS", "SUSPENDUE");
    }

    private Consultation trouverConsultationObligatoire(Long consultationId) throws SQLException {
        Consultation consultation = consultations.trouverParId(consultationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Consultation introuvable avec l'identifiant " + consultationId));
        Long medecinConnecte = medecinConnecteId();
        if (medecinConnecte != null && !medecinConnecte.equals(consultation.getMedecinId())) {
            throw new SecurityException("Vous ne pouvez accéder qu'aux consultations qui vous sont attribuées.");
        }
        return consultation;
    }

    private void verifierPermission(Permission permission) {
        SessionManager.getInstance().exiger(permission);
    }

    private void verifierIdentifiant(Long identifiant, String type) {
        if (identifiant == null || identifiant <= 0) {
            throw new IllegalArgumentException("Identifiant " + type + " invalide.");
        }
    }

    private String normaliserDent(String dent) {
        if (dent == null || dent.isBlank()) {
            return null;
        }
        return dent.trim();
    }

    private Long medecinConnecteId() {
        ma.dentalsoft.domain.Utilisateur utilisateur = SessionManager.getInstance().getUtilisateur();
        return utilisateur == null || !ma.dentalsoft.domain.Role.MEDECIN.equals(utilisateur.getRole().getCode())
                ? null : utilisateur.getIdUtilisateur();
    }
}