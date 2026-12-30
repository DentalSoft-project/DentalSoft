package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.SituationFinanciere;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.SituationFinanciereRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcSituationFinanciereRepository;
import ma.dentalsoft.service.api.SituationFinanciereService;
import ma.dentalsoft.session.SessionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** M6 : consultation des situations financières et réinitialisation réservée au Médecin. */
public class SituationFinanciereServiceImpl implements SituationFinanciereService {

    private final SituationFinanciereRepository sfRepository;

    public SituationFinanciereServiceImpl() {
        this(new JdbcSituationFinanciereRepository());
    }

    public SituationFinanciereServiceImpl(SituationFinanciereRepository sfRepository) {
        this.sfRepository = Objects.requireNonNull(sfRepository);
    }

    @Override
    public SituationFinanciereDTO obtenirParDossier(Long dossierId) throws DentalSoftException {
        verifierAccesLecture();
        if (dossierId == null || dossierId <= 0) {
            throw new ValidationException("L'identifiant de dossier doit être positif.");
        }
        try (Connection cn = ouvrirConnexion()) {
            SituationFinanciere sf = sfRepository.trouverParDossier(cn, dossierId)
                    .orElseThrow(() -> new ValidationException("Situation financière introuvable pour ce dossier."));
            return toDTO(sf);
        } catch (SQLException e) {
            throw new DatabaseException("Échec de la lecture de la situation financière.", e);
        }
    }

    @Override
    public List<SituationFinanciereDTO> listerSituationsFinancieres() throws DentalSoftException {
        Utilisateur utilisateur = verifierAccesLecture();
        Long cabinetId = utilisateur.getCabinetId();
        try (Connection cn = ouvrirConnexion()) {
            List<SituationFinanciere> liste = sfRepository.listerToutes(cn, cabinetId);
            var dtos = new ArrayList<SituationFinanciereDTO>(liste.size());
            for (SituationFinanciere sf : liste) {
                dtos.add(toDTO(sf));
            }
            return dtos;
        } catch (SQLException e) {
            throw new DatabaseException("Échec du chargement des situations financières.", e);
        }
    }

    @Override
    public SituationFinanciereDTO reinitialiserSituationFinanciere(Long sfId) throws DentalSoftException {
        Utilisateur medecin = verifierAccesMedecin();
        if (sfId == null || sfId <= 0) {
            throw new ValidationException("L'identifiant de situation financière doit être positif.");
        }

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                sfRepository.verrouillerParId(cn, sfId)
                        .orElseThrow(() -> new ValidationException("Situation financière introuvable."));
                sfRepository.reinitialiser(cn, sfId, medecin.getIdUtilisateur());
                SituationFinanciere miseAJour = sfRepository.verrouillerParId(cn, sfId)
                        .orElseThrow(() -> new IllegalStateException("Situation financière introuvable après réinitialisation."));
                cn.commit();
                return toDTO(miseAJour);
            } catch (SQLException | DentalSoftException | RuntimeException e) {
                try {
                    cn.rollback();
                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Échec de la réinitialisation de la situation financière.", sql);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion ou transaction de situation financière impossible.", e);
        }
    }

    /** Réutilise la factory existante ; surcharge possible uniquement pour les tests isolés. */
    protected Connection ouvrirConnexion() throws SQLException {
        return JdbcConnectionFactory.getConnection();
    }

    private Utilisateur verifierAccesLecture() {
        var session = SessionManager.getInstance();
        var utilisateur = session.getUtilisateur();
        if (utilisateur == null || !utilisateur.isActif()
                || utilisateur.getIdUtilisateur() == null || utilisateur.getIdUtilisateur() <= 0
                || !("SECRETAIRE".equals(utilisateur.getRole().getCode())
                || "MEDECIN".equals(utilisateur.getRole().getCode()))
                || !session.peut(Permission.GERER_CAISSE)) {
            throw new SecurityException("Accès refusé : session et droits financiers requis.");
        }
        return utilisateur;
    }

    private Utilisateur verifierAccesMedecin() {
        Utilisateur utilisateur = verifierAccesLecture();
        if (!"MEDECIN".equals(utilisateur.getRole().getCode())) {
            throw new SecurityException("Accès refusé : la réinitialisation de la situation financière est réservée au médecin.");
        }
        return utilisateur;
    }

    private SituationFinanciereDTO toDTO(SituationFinanciere sf) {
        return new SituationFinanciereDTO(
                sf.getId(),
                sf.getDossierId(),
                sf.getTotalActes(),
                sf.getTotalPaye(),
                sf.getCredit(),
                sf.getStatut(),
                sf.getEnPromo()
        );
    }
}
