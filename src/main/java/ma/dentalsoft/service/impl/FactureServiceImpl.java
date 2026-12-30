package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Facture;
import ma.dentalsoft.domain.LigneFacture;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.ApercuFactureDTO;
import ma.dentalsoft.dto.ConsultationFacturableDTO;
import ma.dentalsoft.dto.ConsultationMontantsDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.FactureRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFactureRepository;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.api.FactureService;
import ma.dentalsoft.session.SessionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** M6 : aperçu mémoire, génération transactionnelle, validation, annulation et lecture de factures. */
public class FactureServiceImpl implements FactureService {

    private static final BigDecimal MONTANT_MAX = new BigDecimal("9999999999.99");
    private static final BigDecimal ZERO_MONETAIRE = new BigDecimal("0.00");

    private final ConsultationService consultationService;
    private final FactureRepository factureRepository;

    /**
     * Fournir l'instance M5 qui contient les consultations : le service actuel
     * utilise des listes propres à chaque instance. Ne pas en créer une ici.
     */
    public FactureServiceImpl(ConsultationService consultationService) {
        this(consultationService, new JdbcFactureRepository());
    }

    public FactureServiceImpl(ConsultationService consultationService, FactureRepository factureRepository) {
        this.consultationService = Objects.requireNonNull(consultationService);
        this.factureRepository = Objects.requireNonNull(factureRepository);
    }

    @Override
    public ApercuFactureDTO previsualiserFacture(Long consultationId) throws DentalSoftException {
        verifierAcces();
        if (consultationId == null || consultationId <= 0) {
            throw new IllegalArgumentException("L'identifiant de consultation doit être positif.");
        }

        try {
            BigDecimal total = consultationService.calculerTotalConsultation(consultationId);
            return new ApercuFactureDTO(consultationId, verifierMontant(total));
        } catch (SQLException e) {
            throw new DatabaseException("Échec du calcul de l'aperçu de facture.", e);
        }
    }

    @Override
    public FactureDTO genererBrouillon(Long consultationId, String numero) throws DentalSoftException {
        Utilisateur auteur = verifierAcces();
        if (consultationId == null || consultationId <= 0) {
            throw new ValidationException("L'identifiant de consultation doit être positif.");
        }
        return genererBrouillonInterne(auteur, consultationId, null, numero);
    }

    @Override
    public FactureDTO genererBrouillonDepuisConsultation(ConsultationMontantsDTO consultation, String numero)
            throws DentalSoftException {
        Utilisateur auteur = verifierAcces();
        if (consultation == null) {
            throw new ValidationException("La consultation à facturer est obligatoire.");
        }
        if (consultation.consultationId() <= 0) {
            throw new ValidationException("L'identifiant de consultation doit être positif.");
        }
        if (consultation.dossierId() <= 0) {
            throw new ValidationException("L'identifiant du dossier médical doit être positif.");
        }
        return genererBrouillonInterne(auteur, consultation.consultationId(), consultation, numero);
    }

    private FactureDTO genererBrouillonInterne(Utilisateur auteur, long consultationId,
                                               ConsultationMontantsDTO consultationFournie,
                                               String numero) throws DentalSoftException {
        if (numero == null || numero.isBlank() || numero.trim().length() > 50) {
            throw new ValidationException("Le numéro de facture est obligatoire (50 caractères maximum).");
        }

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                ConsultationMontantsDTO consultation = consultationFournie != null
                        ? consultationFournie
                        : factureRepository.verrouillerConsultation(cn, consultationId)
                                .orElseThrow(() -> new ValidationException("Consultation persistée introuvable."));
                if (!"TERMINEE".equals(consultation.statut())) {
                    throw new ValidationException("La consultation doit être validée avant facturation.");
                }
                if (consultation.interventions().isEmpty()) {
                    throw new ValidationException("La consultation ne contient aucune intervention.");
                }
                long cibleConsultationId = consultation.consultationId();
                if (factureRepository.trouverParConsultation(cn, cibleConsultationId).isPresent()) {
                    throw new ValidationException("Une facture existe déjà pour cette consultation.");
                }

                BigDecimal total = ZERO_MONETAIRE;
                var lignes = new ArrayList<LigneFacture>();
                int position = 1;
                for (var ligne : consultation.interventions()) {
                    if (ligne.quantite() <= 0) {
                        throw new ValidationException("La quantité d'intervention doit être positive.");
                    }
                    if (ligne.libelleActeSnapshot() == null || ligne.libelleActeSnapshot().isBlank()) {
                        throw new ValidationException("Le libellé d'acte de l'intervention est obligatoire.");
                    }
                    BigDecimal prix = verifierMontant(ligne.prixUnitaire());
                    total = total.add(prix.multiply(BigDecimal.valueOf(ligne.quantite())));
                    var ligneFacture = new LigneFacture(null, position++,
                            ligne.libelleActeSnapshot().trim(), ligne.quantite(), prix);
                    ligneFacture.setCreePar(auteur.getIdUtilisateur());
                    lignes.add(ligneFacture);
                }
                total = verifierMontant(total);
                long sfId = factureRepository.obtenirSituationFinanciere(
                        cn, consultation.dossierId(), auteur.getIdUtilisateur());
                var facture = new Facture(cibleConsultationId, sfId, numero.trim(),
                        LocalDateTime.now(), total, "BROUILLON");
                facture.setCreePar(auteur.getIdUtilisateur());
                factureRepository.inserer(cn, facture);
                for (var ligneFacture : lignes) {
                    ligneFacture.setFactureId(facture.getId());
                }
                factureRepository.insererLignes(cn, lignes);
                cn.commit();
                return toDTO(facture, ZERO_MONETAIRE);
            } catch (SQLException | DentalSoftException | RuntimeException e) {
                rollbackSilencieux(cn, e);
                if (e instanceof SQLException sql && sql.getErrorCode() == 1062) {
                    throw new ValidationException("Le numéro ou la consultation possède déjà une facture.", e);
                }
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Échec de la génération du brouillon de facture.", sql);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion ou transaction de facturation impossible.", e);
        }
    }

    @Override
    public FactureDTO validerFacture(Long factureId) throws DentalSoftException {
        Utilisateur auteur = verifierAcces();
        validerId(factureId, "facture");

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                Facture facture = factureRepository.verrouillerFacture(cn, factureId)
                        .orElseThrow(() -> new ValidationException("Facture introuvable."));
                if (!"BROUILLON".equals(facture.getStatut())) {
                    throw new ValidationException("Seule une facture BROUILLON peut être validée.");
                }
                factureRepository.valider(cn, factureId, auteur.getIdUtilisateur());
                factureRepository.ajusterSituationFinanciere(
                        cn, facture.getSituationFinanciereId(), facture.getTotal(), auteur.getIdUtilisateur());
                Facture miseAJour = factureRepository.verrouillerFacture(cn, factureId)
                        .orElseThrow(() -> new IllegalStateException("Facture introuvable après validation."));
                BigDecimal totalPaye = factureRepository.calculerTotalPaye(cn, factureId);
                notifierEvenementFacture(cn, miseAJour, "Facture validée prête à encaisser",
                        "Facture " + miseAJour.getNumero() + " validée (" + miseAJour.getTotal() + " DH).",
                        auteur.getIdUtilisateur());
                cn.commit();
                return toDTO(miseAJour, totalPaye);
            } catch (SQLException | DentalSoftException | RuntimeException e) {
                rollbackSilencieux(cn, e);
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Échec de la validation de la facture.", sql);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion ou transaction de validation impossible.", e);
        }
    }

    @Override
    public FactureDTO annulerFacture(Long factureId, String motifAnnulation) throws DentalSoftException {
        Utilisateur auteur = verifierAcces();
        validerId(factureId, "facture");
        if (motifAnnulation == null || motifAnnulation.isBlank() || motifAnnulation.trim().length() > 255) {
            throw new ValidationException("Le motif d'annulation est obligatoire (255 caractères maximum).");
        }
        String motif = motifAnnulation.trim();

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                Facture facture = factureRepository.verrouillerFacture(cn, factureId)
                        .orElseThrow(() -> new ValidationException("Facture introuvable."));
                if ("ANNULEE".equals(facture.getStatut())) {
                    throw new ValidationException("La facture est déjà annulée.");
                }
                BigDecimal totalPaye = factureRepository.calculerTotalPaye(cn, factureId);
                if (totalPaye.signum() > 0) {
                    throw new ValidationException("Impossible d'annuler une facture ayant déjà des paiements.");
                }
                if ("VALIDEE".equals(facture.getStatut())) {
                    factureRepository.ajusterSituationFinanciere(
                            cn, facture.getSituationFinanciereId(),
                            facture.getTotal().negate(), auteur.getIdUtilisateur());
                }
                factureRepository.annuler(cn, factureId, motif, auteur.getIdUtilisateur());
                Facture miseAJour = factureRepository.verrouillerFacture(cn, factureId)
                        .orElseThrow(() -> new IllegalStateException("Facture introuvable après annulation."));
                notifierEvenementFacture(cn, miseAJour, "Facture annulée",
                        "Facture " + miseAJour.getNumero() + " annulée. Motif : " + motif,
                        auteur.getIdUtilisateur());
                cn.commit();
                return toDTO(miseAJour, totalPaye);
            } catch (SQLException | DentalSoftException | RuntimeException e) {
                rollbackSilencieux(cn, e);
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Échec de l'annulation de la facture.", sql);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion ou transaction d'annulation impossible.", e);
        }
    }

    @Override
    public FactureDTO obtenirFacture(Long factureId) throws DentalSoftException {
        verifierAcces();
        validerId(factureId, "facture");
        try (Connection cn = ouvrirConnexion()) {
            Facture facture = factureRepository.trouverParId(cn, factureId)
                    .orElseThrow(() -> new ValidationException("Facture introuvable."));
            BigDecimal totalPaye = factureRepository.calculerTotalPaye(cn, factureId);
            return toDTO(facture, totalPaye);
        } catch (SQLException e) {
            throw new DatabaseException("Échec de la lecture de la facture.", e);
        }
    }

    @Override
    public FactureDTO obtenirFactureParConsultation(Long consultationId) throws DentalSoftException {
        verifierAcces();
        validerId(consultationId, "consultation");
        try (Connection cn = ouvrirConnexion()) {
            Facture facture = factureRepository.trouverParConsultation(cn, consultationId)
                    .orElseThrow(() -> new ValidationException("Aucune facture trouvée pour cette consultation."));
            BigDecimal totalPaye = factureRepository.calculerTotalPaye(cn, facture.getId());
            return toDTO(facture, totalPaye);
        } catch (SQLException e) {
            throw new DatabaseException("Échec de la lecture de la facture par consultation.", e);
        }
    }

    @Override
    public List<FactureDTO> listerFactures() throws DentalSoftException {
        Utilisateur utilisateur = verifierAcces();
        Long cabinetId = utilisateur.getCabinetId();
        try (Connection cn = ouvrirConnexion()) {
            List<Facture> factures = factureRepository.listerToutes(cn, cabinetId);
            var dtos = new ArrayList<FactureDTO>(factures.size());
            for (Facture facture : factures) {
                BigDecimal totalPaye = factureRepository.calculerTotalPaye(cn, facture.getId());
                dtos.add(toDTO(facture, totalPaye));
            }
            return dtos;
        } catch (SQLException e) {
            throw new DatabaseException("Échec du chargement de la liste des factures.", e);
        }
    }

    @Override
    public List<LigneFactureDTO> listerLignesFacture(Long factureId) throws DentalSoftException {
        verifierAcces();
        validerId(factureId, "facture");
        try (Connection cn = ouvrirConnexion()) {
            factureRepository.trouverParId(cn, factureId)
                    .orElseThrow(() -> new ValidationException("Facture introuvable."));
            List<LigneFacture> lignes = factureRepository.listerLignes(cn, factureId);
            var dtos = new ArrayList<LigneFactureDTO>(lignes.size());
            for (LigneFacture ligne : lignes) {
                dtos.add(new LigneFactureDTO(
                        ligne.getId(),
                        ligne.getFactureId(),
                        ligne.getPosition(),
                        ligne.getLibelleActeSnapshot(),
                        ligne.getQuantite(),
                        ligne.getPrixUnitaire()));
            }
            return dtos;
        } catch (SQLException e) {
            throw new DatabaseException("Échec du chargement des lignes de facture.", e);
        }
    }

    @Override
    public List<ConsultationFacturableDTO> listerConsultationsFacturables() throws DentalSoftException {
        Utilisateur utilisateur = verifierAcces();
        Long cabinetId = utilisateur.getCabinetId();
        try (Connection cn = ouvrirConnexion()) {
            return factureRepository.listerConsultationsFacturables(cn, cabinetId);
        } catch (SQLException e) {
            throw new DatabaseException("Échec du chargement des consultations facturables.", e);
        }
    }

    /** Réutilise la factory existante ; surcharge possible uniquement pour les tests isolés. */
    protected Connection ouvrirConnexion() throws SQLException {
        return JdbcConnectionFactory.getConnection();
    }

    private Utilisateur verifierAcces() {
        var session = SessionManager.getInstance();
        var utilisateur = session.getUtilisateur();
        if (utilisateur == null || !utilisateur.isActif()
                || utilisateur.getIdUtilisateur() == null || utilisateur.getIdUtilisateur() <= 0
                || !("SECRETAIRE".equals(utilisateur.getRole().getCode())
                || "MEDECIN".equals(utilisateur.getRole().getCode()))
                || !session.peut(Permission.GERER_CAISSE)) {
            throw new SecurityException("Accès refusé : session et droits de facturation requis.");
        }
        return utilisateur;
    }

    private Utilisateur verifierAccesCloture() {
        var session = SessionManager.getInstance();
        var utilisateur = session.getUtilisateur();
        if (utilisateur == null || !utilisateur.isActif()
                || utilisateur.getIdUtilisateur() == null || utilisateur.getIdUtilisateur() <= 0
                || utilisateur.getRole() == null) {
            throw new SecurityException("Accès refusé : session active requise.");
        }
        String role = utilisateur.getRole().getCode();
        boolean medecinAutorise = "MEDECIN".equals(role)
                && (session.peut(Permission.CONSULTATIONS_MODIFIER)
                || session.peut(Permission.CONSULTATIONS_CREER)
                || session.peut(Permission.GERER_CAISSE));
        boolean secretaireAutorisee = "SECRETAIRE".equals(role) && session.peut(Permission.GERER_CAISSE);
        if (!medecinAutorise && !secretaireAutorisee) {
            throw new SecurityException("Accès refusé : droits de clôture ou facturation requis.");
        }
        return utilisateur;
    }

    @Override
    public FactureDTO facturerConsultationCloturee(ma.dentalsoft.dto.FacturationClotureDTO dto)
            throws DentalSoftException {
        Utilisateur auteur = verifierAccesCloture();
        if (dto == null || dto.consultationId() == null || dto.consultationId() <= 0) {
            throw new ValidationException("Les données de clôture de consultation sont obligatoires.");
        }
        if (dto.dossierId() == null || dto.dossierId() <= 0) {
            throw new ValidationException("Le dossier médical est obligatoire pour la facturation.");
        }
        BigDecimal total = dto.total() != null ? verifierMontant(dto.total()) : ZERO_MONETAIRE;
        if (dto.interventions() != null && !dto.interventions().isEmpty()) {
            BigDecimal somme = ZERO_MONETAIRE;
            for (var l : dto.interventions()) {
                BigDecimal pu = l.prixUnitaire() != null ? l.prixUnitaire() : ZERO_MONETAIRE;
                somme = somme.add(pu.multiply(BigDecimal.valueOf(Math.max(1, l.quantite()))));
            }
            total = verifierMontant(somme.setScale(2, RoundingMode.HALF_UP));
        }

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                // Synchroniser consultation_module (M5) vers consultation (table FK de facture) si nécessaire
                long cibleConsultationId = resoudreConsultationPersistee(cn, dto, auteur.getIdUtilisateur());

                // Empêcher de facturer deux fois la même consultation (§4), mais notifier si impayée
                var existanteOpt = factureRepository.trouverParConsultation(cn, cibleConsultationId);
                if (existanteOpt.isPresent()) {
                    Facture existante = existanteOpt.get();
                    BigDecimal payeExistant = factureRepository.calculerTotalPaye(cn, existante.getId());
                    BigDecimal resteExistant = existante.getTotal().subtract(payeExistant);
                    if (resteExistant.signum() > 0 && !"ANNULEE".equals(existante.getStatut())) {
                        notifierSecretairesFacture(cn, dto, existante.getNumero(), resteExistant, auteur.getIdUtilisateur());
                        cn.commit();
                    }
                    return toDTO(existante, payeExistant);
                }

                long sfId = factureRepository.obtenirSituationFinanciere(cn, dto.dossierId(), auteur.getIdUtilisateur());
                String numero = "FAC-" + java.time.Year.now().getValue() + "-C" + cibleConsultationId;
                LocalDateTime maintenant = dto.dateCloture() != null ? dto.dateCloture() : LocalDateTime.now();

                Facture facture = new Facture(
                        cibleConsultationId, sfId, numero, maintenant, total, "VALIDEE");
                facture.setCreePar(auteur.getIdUtilisateur());
                factureRepository.inserer(cn, facture);

                if (dto.interventions() != null && !dto.interventions().isEmpty()) {
                    List<LigneFacture> lignes = new ArrayList<>();
                    int pos = 1;
                    for (var l : dto.interventions()) {
                        BigDecimal pu = l.prixUnitaire() != null
                                ? l.prixUnitaire().setScale(2, RoundingMode.HALF_UP) : ZERO_MONETAIRE;
                        String lib = (l.libelleActe() == null || l.libelleActe().isBlank())
                                ? "Acte dentaire" : l.libelleActe().trim();
                        var ligneFacture = new LigneFacture(
                                facture.getId(), pos++, lib, Math.max(1, l.quantite()), pu);
                        ligneFacture.setCreePar(auteur.getIdUtilisateur());
                        lignes.add(ligneFacture);
                    }
                    factureRepository.insererLignes(cn, lignes);
                }

                // Ajouter les montants à la situation financière du patient
                factureRepository.ajusterSituationFinanciere(cn, sfId, total, auteur.getIdUtilisateur());

                // Passer le RDV associé en ATTENTE_PAIEMENT (ou CLOTURE si montant nul) dans la salle d'attente
                if (dto.rdvId() != null && dto.rdvId() > 0) {
                    String statutRdv = total.signum() > 0 ? "ATTENTE_PAIEMENT" : "CLOTURE";
                    new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFileAttenteRepository()
                            .changerStatut(cn, dto.rdvId(), statutRdv, auteur.getIdUtilisateur());
                }

                // Notifier toutes les secrétaires du médecin pour vérification, impression et encaissement
                notifierSecretairesFacture(cn, dto, numero, total, auteur.getIdUtilisateur());

                cn.commit();
                return toDTO(facture, ZERO_MONETAIRE);
            } catch (SQLException | RuntimeException e) {
                rollbackSilencieux(cn, e);
                if (e instanceof SQLException sql && sql.getErrorCode() == 1062) {
                    throw new ValidationException("Cette consultation a déjà été facturée.", e);
                }
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Échec de la facturation automatique à la clôture.", sql);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion impossible lors de la facturation automatique.", e);
        }
    }

    private long resoudreConsultationPersistee(
            Connection cn, ma.dentalsoft.dto.FacturationClotureDTO dto, Long auteurId) throws SQLException {
        var verrouillee = factureRepository.verrouillerConsultation(cn, dto.consultationId());
        if (verrouillee.isPresent() && verrouillee.get().dossierId() == dto.dossierId()) {
            return verrouillee.get().consultationId();
        }
        if (dto.rdvId() != null && dto.rdvId() > 0) {
            try (var ps = cn.prepareStatement("SELECT id FROM consultation WHERE rdv_id = ? FOR UPDATE")) {
                ps.setLong(1, dto.rdvId());
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) {
                        long id = rs.getLong(1);
                        try (var upd = cn.prepareStatement("UPDATE consultation SET statut = 'TERMINEE' WHERE id = ?")) {
                            upd.setLong(1, id);
                            upd.executeUpdate();
                        }
                        return id;
                    }
                }
            }
        }
        Long medecinId = dto.medecinId() != null ? dto.medecinId() : auteurId;
        LocalDateTime dateConsult = dto.dateCloture() != null ? dto.dateCloture() : LocalDateTime.now();
        try (var ins = cn.prepareStatement("""
                INSERT INTO consultation (dossier_id, medecin_id, rdv_id, date_consultation, statut, cree_par)
                VALUES (?, ?, ?, ?, 'TERMINEE', ?)
                """, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ins.setLong(1, dto.dossierId());
            ins.setLong(2, medecinId);
            if (dto.rdvId() == null || dto.rdvId() <= 0) {
                ins.setNull(3, java.sql.Types.BIGINT);
            } else {
                ins.setLong(3, dto.rdvId());
            }
            ins.setTimestamp(4, java.sql.Timestamp.valueOf(dateConsult));
            ins.setLong(5, auteurId);
            ins.executeUpdate();
            try (var keys = ins.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Impossible de synchroniser la consultation pour la facturation.");
                }
                return keys.getLong(1);
            }
        }
    }

    protected void notifierSecretairesFacture(
            Connection cn, ma.dentalsoft.dto.FacturationClotureDTO dto,
            String numero, BigDecimal total, Long auteurId) throws SQLException {
        Long medecinId = dto.medecinId() != null ? dto.medecinId() : auteurId;
        if (medecinId == null) return;
        var cabRepo = new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCabinetRepository();
        var notifRepo = new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcNotificationRepository();
        List<Long> secretaires = cabRepo.listerSecretairesDuMedecin(cn, medecinId);
        String patient = resoudreNomPatient(cn, dto);
        for (Long secId : secretaires) {
            var notif = new ma.dentalsoft.domain.Notification(
                    secId,
                    "Facture prête à encaisser",
                    "Facture " + numero + " générée pour " + patient + " (" + total + " DH). Merci de vérifier, imprimer et encaisser.",
                    "FACTURATION",
                    "HAUTE",
                    LocalDateTime.now(),
                    null
            );
            notif.setCreePar(auteurId);
            notifRepo.inserer(cn, notif);
        }
    }

    private String resoudreNomPatient(Connection cn, ma.dentalsoft.dto.FacturationClotureDTO dto) {
        if (dto.patientNomComplet() != null && !dto.patientNomComplet().isBlank()) {
            return dto.patientNomComplet().trim();
        }
        try (var ps = cn.prepareStatement("""
                SELECT CONCAT(p.prenom, ' ', p.nom)
                FROM dossier_medical d
                JOIN patient p ON p.id = d.patient_id
                WHERE d.id = ?
                """)) {
            ps.setLong(1, dto.dossierId());
            try (var rs = ps.executeQuery()) {
                if (rs.next()) {
                    String nom = rs.getString(1);
                    if (nom != null && !nom.isBlank()) {
                        return nom.trim();
                    }
                }
            }
        } catch (SQLException ignored) {
            // Fallback sur l'identifiant du dossier
        }
        return "Dossier #" + dto.dossierId();
    }

    @Override
    public void enregistrerImpression(Long factureId) throws DentalSoftException {
        Utilisateur auteur = verifierAcces();
        validerId(factureId, "facture");
        try (Connection cn = ouvrirConnexion()) {
            factureRepository.enregistrerImpression(cn, factureId, auteur.getIdUtilisateur());
        } catch (SQLException e) {
            throw new DatabaseException("Échec de l'enregistrement de l'impression de la facture.", e);
        }
    }

    private void notifierEvenementFacture(Connection cn, Facture facture, String objet,
                                          String message, Long auteurId) {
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
            var cabRepo = new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCabinetRepository();
            var notifRepo = new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcNotificationRepository();
            var destinataires = new java.util.LinkedHashSet<Long>();
            if (medecinId != null) {
                destinataires.add(medecinId);
                destinataires.addAll(cabRepo.listerSecretairesDuMedecin(cn, medecinId));
            } else if (auteurId != null) {
                destinataires.addAll(cabRepo.listerSecretairesDuMedecin(cn, auteurId));
            }
            for (Long destId : destinataires) {
                var notif = new ma.dentalsoft.domain.Notification(
                        destId, objet, message, "FACTURATION", "NORMALE", LocalDateTime.now(), null);
                notif.setCreePar(auteurId);
                notifRepo.inserer(cn, notif);
            }
        } catch (SQLException ignored) {
            // Ne jamais bloquer une opération de facturation si la notification échoue
        }
    }

    private void validerId(Long id, String nomEntite) throws ValidationException {
        if (id == null || id <= 0) {
            throw new ValidationException("L'identifiant de " + nomEntite + " doit être positif.");
        }
    }

    private void rollbackSilencieux(Connection cn, Exception origine) {
        try {
            cn.rollback();
        } catch (SQLException rollback) {
            origine.addSuppressed(rollback);
        }
    }

    private FactureDTO toDTO(Facture facture, BigDecimal totalPaye) {
        BigDecimal paye = totalPaye != null ? totalPaye : ZERO_MONETAIRE;
        BigDecimal reste = facture.getTotal().subtract(paye);
        String statutReglement;
        if (paye.compareTo(facture.getTotal()) >= 0) {
            statutReglement = "PAYEE";
        } else if (paye.signum() == 0) {
            statutReglement = "NON_PAYEE";
        } else {
            statutReglement = "PARTIELLEMENT_PAYEE";
        }
        return new FactureDTO(
                facture.getId(),
                facture.getConsultationId(),
                facture.getSituationFinanciereId(),
                facture.getNumero(),
                facture.getDateFacture(),
                facture.getTotal(),
                facture.getStatut(),
                facture.getMotifAnnulation(),
                paye,
                reste,
                statutReglement
        );
    }

    private BigDecimal verifierMontant(BigDecimal total) {
        if (total == null || total.signum() < 0 || total.compareTo(MONTANT_MAX) > 0) {
            throw new IllegalStateException("Le montant fourni par la consultation est invalide.");
        }
        try {
            // Aucun arrondi métier inventé : refuser une fraction de centime.
            total = total.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalStateException("Le montant doit être exprimable avec deux décimales.", e);
        }

        return total;
    }
}
