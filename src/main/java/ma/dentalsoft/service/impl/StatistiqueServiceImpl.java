package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.StatistiqueRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcStatistiqueRepository;
import ma.dentalsoft.service.api.StatistiqueService;
import ma.dentalsoft.session.SessionManager;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/** M6 : indicateurs de caisse et tableau de bord (RG-12, BF-33, BF-34). */
public class StatistiqueServiceImpl implements StatistiqueService {

    private final StatistiqueRepository statistiqueRepository;

    public StatistiqueServiceImpl() {
        this(new JdbcStatistiqueRepository());
    }

    public StatistiqueServiceImpl(StatistiqueRepository statistiqueRepository) {
        this.statistiqueRepository = Objects.requireNonNull(statistiqueRepository);
    }

    @Override
    public StatistiqueDTO obtenirStatistiques(LocalDate dateDebut, LocalDate dateFin)
            throws DentalSoftException {
        Utilisateur utilisateur = verifierAcces();
        if (dateDebut == null || dateFin == null) {
            throw new ValidationException("Les dates de début et de fin sont obligatoires.");
        }
        if (dateFin.isBefore(dateDebut)) {
            throw new ValidationException("La date de fin doit être postérieure ou égale à la date de début.");
        }

        LocalDateTime debutPeriode = dateDebut.atStartOfDay();
        LocalDateTime finPeriodeExcluse = dateFin.plusDays(1).atStartOfDay();
        LocalDate aujourdhui = LocalDate.now();
        LocalDateTime debutJour = aujourdhui.atStartOfDay();
        LocalDateTime finJourExcluse = aujourdhui.plusDays(1).atStartOfDay();
        boolean estMedecin = "MEDECIN".equals(utilisateur.getRole().getCode());

        try (Connection cn = ouvrirConnexion()) {
            BigDecimal totalRecettes = statistiqueRepository.calculerRecettes(cn, debutPeriode, finPeriodeExcluse);
            BigDecimal totalCharges = null;
            BigDecimal solde = null;
            if (estMedecin) {
                totalCharges = statistiqueRepository.calculerCharges(cn, debutPeriode, finPeriodeExcluse);
                solde = totalRecettes.subtract(totalCharges);
            }
            long nombreImpayees = statistiqueRepository.compterFacturesImpayees(cn);
            BigDecimal montantImpayes = statistiqueRepository.calculerMontantImpayes(cn);
            long rdvDuJour = statistiqueRepository.compterRdvDuJour(cn, debutJour, finJourExcluse);
            long patientsEnAttente = statistiqueRepository.compterPatientsEnAttente(cn, debutJour, finJourExcluse);

            return new StatistiqueDTO(
                    dateDebut,
                    dateFin,
                    totalRecettes,
                    totalCharges,
                    solde,
                    nombreImpayees,
                    montantImpayes,
                    rdvDuJour,
                    patientsEnAttente
            );
        } catch (SQLException e) {
            throw new DatabaseException("Échec du calcul des statistiques financières.", e);
        }
    }

    @Override
    public StatistiqueDTO obtenirTableauDeBordDuJour() throws DentalSoftException {
        LocalDate aujourdhui = LocalDate.now();
        return obtenirStatistiques(aujourdhui, aujourdhui);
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
            throw new SecurityException("Accès refusé : session et droits financiers requis.");
        }
        return utilisateur;
    }
}
