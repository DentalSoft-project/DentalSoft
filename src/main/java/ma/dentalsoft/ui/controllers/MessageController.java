package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcMessageRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing de la messagerie interne (délègue tout le SQL à {@link JdbcMessageRepository}). */
public class MessageController {

    public record MessageItem(
            long id,
            long expediteurId,
            long destinataireId,
            String correspondant,
            String objet,
            String contenu,
            boolean lu,
            String date
    ) {}

    public record DestinataireOption(long id, String libelle) {
        @Override
        public String toString() {
            return libelle;
        }
    }

    private final JdbcMessageRepository repository;

    public MessageController() {
        this(new JdbcMessageRepository());
    }

    public MessageController(JdbcMessageRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository est obligatoire");
    }

    public int compterNonLus(Long userId) {
        return repository.compterNonLus(userId);
    }

    public List<MessageItem> listerRecus(long userId) throws SQLException {
        return repository.listerRecus(userId);
    }

    public List<MessageItem> listerEnvoyes(long userId) throws SQLException {
        return repository.listerEnvoyes(userId);
    }

    public List<DestinataireOption> listerDestinatairesActifs(long excluUserId) throws SQLException {
        return repository.listerDestinatairesActifs(excluUserId);
    }

    public void envoyer(long expediteurId, long destinataireId, String objet, String contenu) throws SQLException {
        repository.envoyer(expediteurId, destinataireId, objet, contenu);
    }

    public void marquerCommeLu(long messageId) throws SQLException {
        repository.marquerCommeLu(messageId);
    }

    public void supprimer(long messageId) throws SQLException {
        repository.supprimer(messageId);
    }
}
