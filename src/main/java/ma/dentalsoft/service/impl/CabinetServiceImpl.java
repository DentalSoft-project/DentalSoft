package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.CabinetRepository;
import ma.dentalsoft.service.api.CabinetService;
import ma.dentalsoft.session.SessionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/**
 * Implémentation sécurisée du service multi-cabinet :
 * - gestion des cabinets et affectations réservée à l'ADMIN ;
 * - consultation des secrétaires d'un médecin accessible à tout utilisateur connecté (notifications).
 */
public class CabinetServiceImpl implements CabinetService {

    private final CabinetRepository cabinetRepository;

    public CabinetServiceImpl(CabinetRepository cabinetRepository) {
        this.cabinetRepository = Objects.requireNonNull(cabinetRepository, "cabinetRepository");
    }

    protected Connection ouvrirConnexion() throws SQLException {
        return JdbcConnectionFactory.getConnection();
    }

    @Override
    public List<CabinetMedical> listerCabinets() throws DentalSoftException {
        exigerSession();
        try (Connection cn = ouvrirConnexion()) {
            return cabinetRepository.listerTous(cn);
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de charger la liste des cabinets.", e);
        }
    }

    @Override
    public CabinetMedical creerCabinet(CabinetMedical cabinet) throws DentalSoftException {
        Utilisateur admin = exigerAdmin();
        valider(cabinet);
        cabinet.setNom(cabinet.getNom().trim());
        cabinet.setCreePar(admin.getIdUtilisateur());
        try (Connection cn = ouvrirConnexion()) {
            return cabinetRepository.inserer(cn, cabinet);
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de créer le cabinet médical.", e);
        }
    }

    @Override
    public CabinetMedical modifierCabinet(CabinetMedical cabinet) throws DentalSoftException {
        Utilisateur admin = exigerAdmin();
        if (cabinet == null || cabinet.getId() == null) {
            throw new ValidationException("L'identifiant du cabinet est obligatoire.");
        }
        valider(cabinet);
        cabinet.setNom(cabinet.getNom().trim());
        cabinet.setModifiePar(admin.getIdUtilisateur());
        try (Connection cn = ouvrirConnexion()) {
            cabinetRepository.modifier(cn, cabinet);
            return cabinet;
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de modifier le cabinet médical.", e);
        }
    }

    @Override
    public void affecterUtilisateurAuCabinet(Long utilisateurId, Long cabinetId) throws DentalSoftException {
        exigerAdmin();
        if (utilisateurId == null) {
            throw new ValidationException("L'utilisateur est obligatoire.");
        }
        try (Connection cn = ouvrirConnexion()) {
            cabinetRepository.affecterUtilisateurAuCabinet(cn, utilisateurId, cabinetId);
        } catch (SQLException e) {
            throw new DatabaseException("Impossible d'affecter l'utilisateur au cabinet.", e);
        }
    }

    @Override
    public List<Long> listerSecretairesDuMedecin(Long medecinId) throws DentalSoftException {
        exigerSession();
        if (medecinId == null) return List.of();
        try (Connection cn = ouvrirConnexion()) {
            return cabinetRepository.listerSecretairesDuMedecin(cn, medecinId);
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de charger les secrétaires du médecin.", e);
        }
    }

    @Override
    public List<Long> listerMedecinsDeLaSecretaire(Long secretaireId) throws DentalSoftException {
        exigerSession();
        if (secretaireId == null) return List.of();
        try (Connection cn = ouvrirConnexion()) {
            return cabinetRepository.listerMedecinsDeLaSecretaire(cn, secretaireId);
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de charger les médecins de la secrétaire.", e);
        }
    }

    @Override
    public void associerSecretaire(Long medecinId, Long secretaireId) throws DentalSoftException {
        Utilisateur admin = exigerAdmin();
        if (medecinId == null || secretaireId == null) {
            throw new ValidationException("Le médecin et la secrétaire sont obligatoires.");
        }
        if (medecinId.equals(secretaireId)) {
            throw new ValidationException("Un utilisateur ne peut pas être associé à lui-même.");
        }
        try (Connection cn = ouvrirConnexion()) {
            cabinetRepository.associerSecretaire(cn, medecinId, secretaireId, admin.getIdUtilisateur());
        } catch (SQLException e) {
            throw new DatabaseException("Impossible d'associer la secrétaire au médecin.", e);
        }
    }

    @Override
    public void dissocierSecretaire(Long medecinId, Long secretaireId) throws DentalSoftException {
        exigerAdmin();
        if (medecinId == null || secretaireId == null) {
            throw new ValidationException("Le médecin et la secrétaire sont obligatoires.");
        }
        try (Connection cn = ouvrirConnexion()) {
            cabinetRepository.dissocierSecretaire(cn, medecinId, secretaireId);
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de dissocier la secrétaire du médecin.", e);
        }
    }

    private static Utilisateur exigerSession() throws DentalSoftException {
        Utilisateur u = SessionManager.getInstance().getUtilisateur();
        if (u == null) {
            throw new SecurityException("Session utilisateur requise.");
        }
        return u;
    }

    private static Utilisateur exigerAdmin() throws DentalSoftException {
        Utilisateur u = exigerSession();
        if (u.getRole() == null || !Role.ADMIN.equals(u.getRole().getCode())) {
            throw new SecurityException("Accès réservé à l'administrateur.");
        }
        return u;
    }

    private static void valider(CabinetMedical c) throws ValidationException {
        if (c == null || c.getNom() == null || c.getNom().isBlank()) {
            throw new ValidationException("Le nom du cabinet est obligatoire.");
        }
        if (c.getNom().trim().length() > 120) {
            throw new ValidationException("Le nom du cabinet ne doit pas dépasser 120 caractères.");
        }
        if (c.getEmail() != null && !c.getEmail().isBlank() && !c.getEmail().contains("@")) {
            throw new ValidationException("Adresse e-mail du cabinet invalide.");
        }
    }
}
