package ma.dentalsoft.service;

import ma.dentalsoft.config.TransactionManager;
import ma.dentalsoft.domain.OrdonnanceMedicament;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.dto.MedicamentDTO;
import ma.dentalsoft.dto.MedicamentSaisieDTO;
import ma.dentalsoft.repository.api.OrdonnanceMedicamentRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcOrdonnanceMedicamentRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

public final class MedicamentService {
    private final OrdonnanceMedicamentRepository repository;
    private final TransactionManager transactions;

    public MedicamentService() {
        this(new JdbcOrdonnanceMedicamentRepository(), new TransactionManager());
    }

    public MedicamentService(OrdonnanceMedicamentRepository repository, TransactionManager transactions) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    public List<MedicamentDTO> listerTous() throws SQLException {
        verifierAcces(Permission.ORDONNANCES_CONSULTER);
        return transactions.execute(connection -> repository.lister(connection, false)
                .stream().map(MedicamentService::versDTO).toList());
    }

    public List<MedicamentDTO> listerActifs() throws SQLException {
        verifierAcces(Permission.ORDONNANCES_CONSULTER);
        return transactions.execute(connection -> repository.lister(connection, true)
                .stream().map(MedicamentService::versDTO).toList());
    }

    public MedicamentDTO trouverParId(long medicamentId) throws SQLException {
        verifierAcces(Permission.ORDONNANCES_CONSULTER);
        verifierId(medicamentId);
        return transactions.execute(connection -> repository.trouverParId(connection, medicamentId)
                .map(MedicamentService::versDTO)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Médicament introuvable : " + medicamentId)));
    }

    public MedicamentDTO ajouter(MedicamentSaisieDTO saisie) throws SQLException {
        verifierGestion(Permission.ORDONNANCES_CREER);
        OrdonnanceMedicament valeur = validerEtNormaliser(saisie);
        return transactions.execute(connection -> {
            if (repository.existeEquivalent(
                    connection, valeur.nom(), valeur.forme(), valeur.dosage(), null)) {
                throw new IllegalArgumentException("Ce médicament existe déjà dans le catalogue.");
            }
            return versDTO(repository.inserer(connection, valeur));
        });
    }

    public MedicamentDTO modifier(long medicamentId, MedicamentSaisieDTO saisie) throws SQLException {
        verifierGestion(Permission.ORDONNANCES_MODIFIER);
        verifierId(medicamentId);
        OrdonnanceMedicament valeur = validerEtNormaliser(saisie);
        return transactions.execute(connection -> {
            OrdonnanceMedicament existant = repository.trouverParId(connection, medicamentId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Médicament introuvable : " + medicamentId));
            if (repository.existeEquivalent(
                    connection, valeur.nom(), valeur.forme(), valeur.dosage(), medicamentId)) {
                throw new IllegalArgumentException("Ce médicament existe déjà dans le catalogue.");
            }
            OrdonnanceMedicament modifie = new OrdonnanceMedicament(medicamentId, valeur.nom(), valeur.forme(),
                    valeur.dosage(), valeur.description(), existant.actif());
            return versDTO(repository.modifier(connection, modifie));
        });
    }

    public MedicamentDTO changerDisponibilite(long medicamentId, boolean actif) throws SQLException {
        verifierGestion(Permission.ORDONNANCES_ARCHIVER);
        verifierId(medicamentId);
        return transactions.execute(connection -> versDTO(
                repository.changerDisponibilite(connection, medicamentId, actif)));
    }

    private OrdonnanceMedicament validerEtNormaliser(MedicamentSaisieDTO saisie) {
        if (saisie == null) {
            throw new IllegalArgumentException("Les données du médicament sont obligatoires.");
        }
        String nom = normaliserObligatoire(saisie.nom(), "Le nom du médicament est obligatoire.");
        String forme = normaliserObligatoire(saisie.forme(), "La forme du médicament est obligatoire.");
        String dosage = normaliserObligatoire(saisie.dosage(), "Le dosage du médicament est obligatoire.");
        if (nom.length() > 150 || forme.length() > 80 || dosage.length() > 80) {
            throw new IllegalArgumentException("Les champs du médicament dépassent la longueur autorisée.");
        }
        String description = saisie.description() == null ? "" : saisie.description().trim();
        if (description.length() > 500) {
            throw new IllegalArgumentException("La description ne peut dépasser 500 caractères.");
        }
        return new OrdonnanceMedicament(null, nom, forme, dosage, description, true);
    }

    private String normaliserObligatoire(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return valeur.trim();
    }

    private void verifierAcces(Permission permission) {
        ma.dentalsoft.domain.Utilisateur utilisateur =
                ma.dentalsoft.session.SessionManager.getInstance().getUtilisateur();
        if (utilisateur == null
                || (!ma.dentalsoft.domain.Role.MEDECIN.equals(utilisateur.getRole().getCode())
                && !ma.dentalsoft.domain.Role.ADMIN.equals(utilisateur.getRole().getCode()))) {
            throw new SecurityException("Accès réservé au médecin ou à l'administrateur.");
        }
        ma.dentalsoft.session.SessionManager.getInstance().exiger(permission);
    }

    private void verifierGestion(Permission permission) {
        verifierAcces(permission);
    }

    private void verifierId(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Identifiant de médicament invalide.");
        }
    }

    private static MedicamentDTO versDTO(OrdonnanceMedicament medicament) {
        return new MedicamentDTO(medicament.id(), medicament.nom(), medicament.forme(),
                medicament.dosage(), medicament.description(), medicament.actif());
    }
}
