package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Charge;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.ChargeDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.ChargeRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcChargeRepository;
import ma.dentalsoft.service.api.ChargeService;
import ma.dentalsoft.session.SessionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** M6 : gestion des charges du cabinet (réservée au Médecin selon la matrice §1.4.1). */
public class ChargeServiceImpl implements ChargeService {

    private static final BigDecimal MONTANT_MAX = new BigDecimal("9999999999.99");

    private final ChargeRepository chargeRepository;

    public ChargeServiceImpl() {
        this(new JdbcChargeRepository());
    }

    public ChargeServiceImpl(ChargeRepository chargeRepository) {
        this.chargeRepository = Objects.requireNonNull(chargeRepository);
    }

    @Override
    public ChargeDTO enregistrerCharge(String titre, String description, BigDecimal montant,
                                     LocalDateTime dateCharge) throws DentalSoftException {
        Utilisateur auteur = verifierAccesMedecin();
        if (titre == null || titre.isBlank() || titre.trim().length() > 120) {
            throw new ValidationException("Le titre de la charge est obligatoire (120 caractères maximum).");
        }
        BigDecimal montantValide = verifierMontantPositif(montant);
        String descValide = (description == null || description.isBlank()) ? null : description.trim();
        LocalDateTime dateValide = (dateCharge != null) ? dateCharge : LocalDateTime.now();

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                long cabinetId = chargeRepository.obtenirCabinetId(cn, auteur.getIdUtilisateur());
                var charge = new Charge(cabinetId, auteur.getIdUtilisateur(),
                        titre.trim(), descValide, montantValide, dateValide);
                charge.setCreePar(auteur.getIdUtilisateur());
                chargeRepository.inserer(cn, charge);
                cn.commit();
                return toDTO(charge);
            } catch (SQLException | RuntimeException e) {
                rollbackSilencieux(cn, e);
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Échec de l'enregistrement de la charge.", sql);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion ou transaction de charge impossible.", e);
        }
    }

    @Override
    public ChargeDTO obtenirCharge(Long chargeId) throws DentalSoftException {
        verifierAccesMedecin();
        if (chargeId == null || chargeId <= 0) {
            throw new ValidationException("L'identifiant de charge doit être positif.");
        }
        try (Connection cn = ouvrirConnexion()) {
            Charge charge = chargeRepository.trouverParId(cn, chargeId)
                    .orElseThrow(() -> new ValidationException("Charge introuvable."));
            return toDTO(charge);
        } catch (SQLException e) {
            throw new DatabaseException("Échec de la lecture de la charge.", e);
        }
    }

    @Override
    public List<ChargeDTO> listerToutesCharges() throws DentalSoftException {
        verifierAccesMedecin();
        try (Connection cn = ouvrirConnexion()) {
            return mapListe(chargeRepository.listerToutes(cn));
        } catch (SQLException e) {
            throw new DatabaseException("Échec du chargement de la liste des charges.", e);
        }
    }

    @Override
    public List<ChargeDTO> listerChargesParPeriode(LocalDate dateDebut, LocalDate dateFin)
            throws DentalSoftException {
        verifierAccesMedecin();
        validerPeriode(dateDebut, dateFin);
        try (Connection cn = ouvrirConnexion()) {
            return mapListe(chargeRepository.listerParPeriode(
                    cn, dateDebut.atStartOfDay(), dateFin.plusDays(1).atStartOfDay()));
        } catch (SQLException e) {
            throw new DatabaseException("Échec du chargement des charges sur la période.", e);
        }
    }

    @Override
    public BigDecimal calculerTotalCharges(LocalDate dateDebut, LocalDate dateFin)
            throws DentalSoftException {
        verifierAccesMedecin();
        validerPeriode(dateDebut, dateFin);
        try (Connection cn = ouvrirConnexion()) {
            return chargeRepository.calculerTotalParPeriode(
                    cn, dateDebut.atStartOfDay(), dateFin.plusDays(1).atStartOfDay());
        } catch (SQLException e) {
            throw new DatabaseException("Échec du calcul du total des charges.", e);
        }
    }

    /** Réutilise la factory existante ; surcharge possible uniquement pour les tests isolés. */
    protected Connection ouvrirConnexion() throws SQLException {
        return JdbcConnectionFactory.getConnection();
    }

    private Utilisateur verifierAccesMedecin() {
        var session = SessionManager.getInstance();
        var utilisateur = session.getUtilisateur();
        if (utilisateur == null || !utilisateur.isActif()
                || utilisateur.getIdUtilisateur() == null || utilisateur.getIdUtilisateur() <= 0
                || !"MEDECIN".equals(utilisateur.getRole().getCode())
                || !session.peut(Permission.GERER_CAISSE)) {
            throw new SecurityException("Accès refusé : la gestion des charges est réservée au médecin.");
        }
        return utilisateur;
    }

    private BigDecimal verifierMontantPositif(BigDecimal montant) throws ValidationException {
        if (montant == null || montant.signum() <= 0 || montant.compareTo(MONTANT_MAX) > 0) {
            throw new ValidationException("Le montant de la charge doit être strictement positif.");
        }
        try {
            return montant.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new ValidationException("Le montant de la charge doit avoir au maximum deux décimales.", e);
        }
    }

    private void validerPeriode(LocalDate dateDebut, LocalDate dateFin) throws ValidationException {
        if (dateDebut == null || dateFin == null) {
            throw new ValidationException("Les dates de début et de fin sont obligatoires.");
        }
        if (dateFin.isBefore(dateDebut)) {
            throw new ValidationException("La date de fin doit être postérieure ou égale à la date de début.");
        }
    }

    private void rollbackSilencieux(Connection cn, Exception origine) {
        try {
            cn.rollback();
        } catch (SQLException rollback) {
            origine.addSuppressed(rollback);
        }
    }

    private List<ChargeDTO> mapListe(List<Charge> charges) {
        var dtos = new ArrayList<ChargeDTO>(charges.size());
        for (Charge charge : charges) {
            dtos.add(toDTO(charge));
        }
        return dtos;
    }

    private ChargeDTO toDTO(Charge charge) {
        return new ChargeDTO(
                charge.getId(),
                charge.getCabinetId(),
                charge.getAuteurId(),
                charge.getTitre(),
                charge.getDescription(),
                charge.getMontant(),
                charge.getDateCharge()
        );
    }
}
