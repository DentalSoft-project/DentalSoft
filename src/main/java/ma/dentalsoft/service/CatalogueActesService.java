package ma.dentalsoft.service;

import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.repository.api.ActeCatalogueRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcActeCatalogueRepository;
import ma.dentalsoft.security.SessionManager;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CatalogueActesService {
    private final ActeCatalogueRepository repository;

    public CatalogueActesService() {
        this(new JdbcActeCatalogueRepository());
    }

    public CatalogueActesService(ActeCatalogueRepository repository) {
        this.repository = repository;
    }

    public List<Acte> listerTous() throws SQLException {
        return repository.listerTous();
    }

    public List<Acte> listerActifs() throws SQLException {
        return repository.listerActifs();
    }

    public Acte ajouter(String libelle, String categorie, String description, BigDecimal prix) throws SQLException {
        verifierDroitsModification();
        valider(libelle, categorie, prix, null);

        return repository.inserer(new Acte(null, normaliser(libelle), normaliser(categorie),
                normaliserDescription(description), prix, true));
    }

    public Acte modifier(long acteId, String libelle, String categorie, String description, BigDecimal prix)
            throws SQLException {
        verifierDroitsModification();
        Acte existant = trouverParId(acteId);
        valider(libelle, categorie, prix, acteId);

        Acte modifie = new Acte(existant.getId(), normaliser(libelle), normaliser(categorie),
                normaliserDescription(description), prix, existant.isActif());
        return repository.modifier(modifie);
    }

    public Acte changerDisponibilite(long acteId, boolean actif) throws SQLException {
        verifierDroitsModification();
        Acte existant = trouverParId(acteId);
        if (existant.isActif() == actif) {
            return existant;
        }
        return repository.changerDisponibilite(acteId, actif);
    }

    private void verifierDroitsModification() {
        if (!SessionManager.hasAccess("MEDECIN") && !SessionManager.hasAccess("ADMIN")) {
            throw new SecurityException("Seul un médecin ou un administrateur peut gérer le catalogue des actes.");
        }
    }

    private void valider(String libelle, String categorie, BigDecimal prix, Long idExclu) throws SQLException {
        if (libelle == null || libelle.isBlank()) {
            throw new IllegalArgumentException("Le libellé de l'acte est obligatoire.");
        }
        if (categorie == null || categorie.isBlank()) {
            throw new IllegalArgumentException("La catégorie de l'acte est obligatoire.");
        }
        if (prix == null || prix.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le prix doit être un montant positif ou nul.");
        }
        boolean doublon = repository.listerTous().stream().anyMatch(acte ->
                !acte.getId().equals(idExclu)
                        && acte.getLibelle().equalsIgnoreCase(libelle.trim()));
        if (doublon) {
            throw new IllegalArgumentException("Un acte portant ce libellé existe déjà dans le catalogue.");
        }
    }

    private Acte trouverParId(long acteId) throws SQLException {
        Optional<Acte> acte = repository.trouverParId(acteId);
        return acte
                .orElseThrow(() -> new IllegalArgumentException("Acte introuvable avec l'identifiant " + acteId));
    }

    private String normaliser(String valeur) {
        return valeur.trim();
    }

    private String normaliserDescription(String description) {
        return description == null ? "" : description.trim();
    }
}
