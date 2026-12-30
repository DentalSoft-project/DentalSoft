package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Facture;
import ma.dentalsoft.domain.Paiement;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Revenu;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.FactureRepository;
import ma.dentalsoft.repository.api.PaiementRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFactureRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcPaiementRepository;
import ma.dentalsoft.service.api.PaiementService;
import ma.dentalsoft.session.SessionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** M6 : encaissements transactionnels, idempotence par référence et rapprochement SF / revenu. */
public class PaiementServiceImpl implements PaiementService {

    private static final BigDecimal MONTANT_MAX = new BigDecimal("9999999999.99");
    private static final Set<String> MODES_AUTORISES = Set.of("ESPECES", "CARTE", "CHEQUE", "VIREMENT");

    private final FactureRepository factureRepository;
    private final PaiementRepository paiementRepository;

    public PaiementServiceImpl() {
        this(new JdbcFactureRepository(), new JdbcPaiementRepository());
    }

    public PaiementServiceImpl(FactureRepository factureRepository, PaiementRepository paiementRepository) {
        this.factureRepository = Objects.requireNonNull(factureRepository);
        this.paiementRepository = Objects.requireNonNull(paiementRepository);
    }

    @Override
    public PaiementDTO enregistrerPaiement(Long factureId, BigDecimal montant, String mode, String reference)
            throws DentalSoftException {
        Utilisateur auteur = verifierAcces();
        validerId(factureId, "facture");
        BigDecimal montantValide = verifierMontantPositif(montant);
        String modeValide = verifierMode(mode);
        String refValide = verifierReference(reference);

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                Facture facture = factureRepository.verrouillerFacture(cn, factureId)
                        .orElseThrow(() -> new ValidationException("Facture introuvable."));
                if (!"VALIDEE".equals(facture.getStatut())) {
                    throw new ValidationException("Seule une facture VALIDEE peut recevoir un paiement.");
                }
                if (paiementRepository.trouverParReference(cn, refValide).isPresent()) {
                    throw new ValidationException("Un paiement avec cette référence existe déjà.");
                }
                BigDecimal totalPaye = factureRepository.calculerTotalPaye(cn, factureId);
                BigDecimal reste = facture.getTotal().subtract(totalPaye);
                if (montantValide.compareTo(reste) > 0) {
                    throw new ValidationException(
                            "Le montant dépasse le reste à payer (" + reste + " MAD).");
                }

                LocalDateTime maintenant = LocalDateTime.now();
                var paiement = new Paiement(factureId, auteur.getIdUtilisateur(),
                        refValide, maintenant, montantValide, modeValide);
                paiement.setCreePar(auteur.getIdUtilisateur());
                paiementRepository.inserer(cn, paiement);

                paiementRepository.crediterSituationFinanciere(
                        cn, facture.getSituationFinanciereId(), montantValide, auteur.getIdUtilisateur());

                long cabinetId = paiementRepository.obtenirCabinetId(cn, auteur.getIdUtilisateur());
                var revenu = new Revenu(cabinetId, auteur.getIdUtilisateur(), paiement.getId(),
                        "Paiement facture " + facture.getNumero(),
                        "Mode : " + modeValide + " | Réf : " + refValide,
                        montantValide, maintenant);
                revenu.setCreePar(auteur.getIdUtilisateur());
                paiementRepository.insererRevenu(cn, revenu);

                BigDecimal nouveauReste = reste.subtract(montantValide);
                if (nouveauReste.signum() <= 0) {
                    cloturerRdvSiSolde(cn, facture.getConsultationId(), auteur.getIdUtilisateur());
                }

                notifierEncaissement(cn, facture, paiement, nouveauReste, auteur);

                cn.commit();
                return toDTO(paiement);
            } catch (SQLException | DentalSoftException | RuntimeException e) {
                rollbackSilencieux(cn, e);
                if (e instanceof SQLException sql && sql.getErrorCode() == 1062) {
                    throw new ValidationException("Un paiement avec cette référence existe déjà.", e);
                }
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Échec de l'enregistrement du paiement.", sql);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion ou transaction de paiement impossible.", e);
        }
    }

    @Override
    public PaiementDTO obtenirPaiement(Long paiementId) throws DentalSoftException {
        verifierAcces();
        validerId(paiementId, "paiement");
        try (Connection cn = ouvrirConnexion()) {
            Paiement paiement = paiementRepository.trouverParId(cn, paiementId)
                    .orElseThrow(() -> new ValidationException("Paiement introuvable."));
            return toDTO(paiement);
        } catch (SQLException e) {
            throw new DatabaseException("Échec de la lecture du paiement.", e);
        }
    }

    @Override
    public List<PaiementDTO> listerPaiementsFacture(Long factureId) throws DentalSoftException {
        verifierAcces();
        validerId(factureId, "facture");
        try (Connection cn = ouvrirConnexion()) {
            factureRepository.trouverParId(cn, factureId)
                    .orElseThrow(() -> new ValidationException("Facture introuvable."));
            List<Paiement> paiements = paiementRepository.listerParFacture(cn, factureId);
            var dtos = new ArrayList<PaiementDTO>(paiements.size());
            for (Paiement paiement : paiements) {
                dtos.add(toDTO(paiement));
            }
            return dtos;
        } catch (SQLException e) {
            throw new DatabaseException("Échec du chargement des paiements de la facture.", e);
        }
    }

    /** Réutilise la factory existante ; surcharge possible uniquement pour les tests isolés. */
    protected Connection ouvrirConnexion() throws SQLException {
        return JdbcConnectionFactory.getConnection();
    }

    private void cloturerRdvSiSolde(Connection cn, Long consultationId, Long auteurId) {
        if (consultationId == null) {
            return;
        }
        try {
            Long rdvId = null;
            try (var ps = cn.prepareStatement("SELECT rdv_id FROM consultation WHERE id = ?")) {
                ps.setLong(1, consultationId);
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) {
                        long v = rs.getLong(1);
                        if (!rs.wasNull()) rdvId = v;
                    }
                }
            }
            if (rdvId == null) {
                try (var ps = cn.prepareStatement("SELECT rdv_id FROM consultation_module WHERE id = ?")) {
                    ps.setLong(1, consultationId);
                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) {
                            long v = rs.getLong(1);
                            if (!rs.wasNull()) rdvId = v;
                        }
                    }
                } catch (SQLException ignored) {
                    // Table consultation_module absente dans certains environnements de test isolés
                }
            }
            if (rdvId != null) {
                try (var ps = cn.prepareStatement("""
                        UPDATE rdv
                        SET statut = 'CLOTURE',
                            modifie_par = ?,
                            date_derniere_modification = CURRENT_TIMESTAMP
                        WHERE id = ? AND statut = 'ATTENTE_PAIEMENT'
                        """)) {
                    if (auteurId == null) ps.setNull(1, java.sql.Types.BIGINT);
                    else ps.setLong(1, auteurId);
                    ps.setLong(2, rdvId);
                    ps.executeUpdate();
                }
            }
        } catch (SQLException ignored) {
            // Ne jamais faire échouer un encaissement si le RDV lié est absent ou déjà clôturé
        }
    }

    private void notifierEncaissement(Connection cn, Facture facture, Paiement paiement,
                                      BigDecimal nouveauReste, Utilisateur auteur) {
        try {
            Long medecinId = null;
            try (var ps = cn.prepareStatement("SELECT medecin_id FROM consultation WHERE id = ?")) {
                ps.setLong(1, facture.getConsultationId());
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) {
                        long id = rs.getLong(1);
                        if (!rs.wasNull()) medecinId = id;
                    }
                }
            }
            var notifRepo = new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcNotificationRepository();
            var cabRepo = new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCabinetRepository();
            String etatSolde = nouveauReste.signum() <= 0
                    ? "Facture entièrement réglée."
                    : "Reste à payer : " + nouveauReste + " DH.";
            String msg = "Paiement de " + paiement.getMontant() + " DH (" + paiement.getMode()
                    + ") enregistré sur la facture " + facture.getNumero() + ". " + etatSolde;

            var destinataires = new java.util.LinkedHashSet<Long>();
            if (medecinId != null) {
                destinataires.add(medecinId);
                destinataires.addAll(cabRepo.listerSecretairesDuMedecin(cn, medecinId));
            } else {
                destinataires.addAll(cabRepo.listerSecretairesDuMedecin(cn, auteur.getIdUtilisateur()));
            }
            destinataires.add(auteur.getIdUtilisateur());

            for (Long destId : destinataires) {
                var notif = new ma.dentalsoft.domain.Notification(
                        destId,
                        nouveauReste.signum() <= 0 ? "Facture réglée (paiement)" : "Paiement encaissé",
                        msg,
                        "PAIEMENT",
                        "NORMALE",
                        LocalDateTime.now(),
                        null);
                notif.setCreePar(auteur.getIdUtilisateur());
                notifRepo.inserer(cn, notif);
            }
        } catch (SQLException ignored) {
            // Ne jamais faire échouer l'encaissement si la notification échoue
        }
    }

    private Utilisateur verifierAcces() {
        var session = SessionManager.getInstance();
        var utilisateur = session.getUtilisateur();
        if (utilisateur == null || !utilisateur.isActif()
                || utilisateur.getIdUtilisateur() == null || utilisateur.getIdUtilisateur() <= 0
                || !("SECRETAIRE".equals(utilisateur.getRole().getCode())
                || "MEDECIN".equals(utilisateur.getRole().getCode()))
                || !session.peut(Permission.GERER_CAISSE)) {
            throw new SecurityException("Accès refusé : session et droits d'encaissement requis.");
        }
        return utilisateur;
    }

    private void validerId(Long id, String nomEntite) throws ValidationException {
        if (id == null || id <= 0) {
            throw new ValidationException("L'identifiant de " + nomEntite + " doit être positif.");
        }
    }

    private BigDecimal verifierMontantPositif(BigDecimal montant) throws ValidationException {
        if (montant == null || montant.signum() <= 0 || montant.compareTo(MONTANT_MAX) > 0) {
            throw new ValidationException("Le montant du paiement doit être strictement positif.");
        }
        try {
            return montant.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new ValidationException("Le montant du paiement doit avoir au maximum deux décimales.", e);
        }
    }

    private String verifierMode(String mode) throws ValidationException {
        if (mode == null || mode.isBlank()) {
            throw new ValidationException("Le mode de paiement est obligatoire.");
        }
        String normalise = mode.trim().toUpperCase(Locale.ROOT);
        if (!MODES_AUTORISES.contains(normalise)) {
            throw new ValidationException("Mode de paiement non supporté : " + mode);
        }
        return normalise;
    }

    private String verifierReference(String reference) throws ValidationException {
        if (reference == null || reference.isBlank() || reference.trim().length() > 36) {
            throw new ValidationException("La référence de paiement est obligatoire (36 caractères maximum).");
        }
        return reference.trim();
    }

    private void rollbackSilencieux(Connection cn, Exception origine) {
        try {
            cn.rollback();
        } catch (SQLException rollback) {
            origine.addSuppressed(rollback);
        }
    }

    private PaiementDTO toDTO(Paiement paiement) {
        return new PaiementDTO(
                paiement.getId(),
                paiement.getFactureId(),
                paiement.getAuteurId(),
                paiement.getReference(),
                paiement.getDatePaiement(),
                paiement.getMontant(),
                paiement.getMode()
        );
    }
}
