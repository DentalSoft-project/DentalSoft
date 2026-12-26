package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Notification;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.dto.FileAttenteItemDTO;
import ma.dentalsoft.repository.api.CabinetRepository;
import ma.dentalsoft.repository.api.FileAttenteRepository;
import ma.dentalsoft.repository.api.NotificationRepository;
import ma.dentalsoft.session.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FileAttenteServiceImplTest {

    @AfterEach
    void tearDown() {
        SessionManager.getInstance().fermer();
    }

    @Test
    void parcoursCompletNotifieMedecinPuisToutesLesSecretaires() throws Exception {
        List<Notification> notifsEnvoyees = new ArrayList<>();
        final String[] statutCourant = {"PLANIFIE"};
        final String[] salleCourante = {"Salle 1"};

        FileAttenteRepository faRepo = new FileAttenteRepository() {
            @Override
            public List<FileAttenteItemDTO> listerRdvDuJour(Connection cn, LocalDate jour, Long cabinetId, Long medecinId) {
                return List.of(itemCourant(statutCourant[0], salleCourante[0]));
            }
            @Override
            public Optional<FileAttenteItemDTO> trouverParRdvId(Connection cn, Long rdvId) {
                return Optional.of(itemCourant(statutCourant[0], salleCourante[0]));
            }
            @Override
            public void confirmerArrivee(Connection cn, Long rdvId, String salle, LocalDateTime arriveeAt, Long modifiePar) {
                statutCourant[0] = "EN_ATTENTE";
                salleCourante[0] = salle;
            }
            @Override
            public void changerStatut(Connection cn, Long rdvId, String nouveauStatut, Long modifiePar) {
                statutCourant[0] = nouveauStatut;
            }
        };

        CabinetRepository cabRepo = (CabinetRepository) Proxy.newProxyInstance(
                CabinetRepository.class.getClassLoader(),
                new Class<?>[]{CabinetRepository.class},
                (proxy, method, args) -> "listerSecretairesDuMedecin".equals(method.getName())
                        ? List.of(3L, 4L) : null);

        NotificationRepository notifRepo = new NotificationRepository() {
            @Override
            public Notification inserer(Connection cn, Notification n) {
                notifsEnvoyees.add(n);
                return n;
            }
            @Override public Optional<Notification> trouverParId(Connection cn, long id) { return Optional.empty(); }
            @Override public List<Notification> listerParUtilisateur(Connection cn, long uid, boolean nl) { return List.of(); }
            @Override public void marquerCommeLue(Connection cn, long id, long mod, LocalDateTime dt) {}
        };

        Connection fakeCn = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (p, m, a) -> "getAutoCommit".equals(m.getName()) ? Boolean.TRUE : null);

        FileAttenteServiceImpl service = new FileAttenteServiceImpl(faRepo, cabRepo, notifRepo) {
            @Override protected Connection ouvrirConnexion() { return fakeCn; }
        };

        // 1. Secrétaire confirme présence -> EN_ATTENTE + notification au médecin (ID 2)
        SessionManager.getInstance().ouvrir(new Secretaire(
                3L, "Bennani", "Imane", "sec", "h", true,
                new Role(3L, Role.SECRETAIRE, "Secrétaire", Set.of()), "CNSS1", 5.0));
        FileAttenteItemDTO enAttente = service.confirmerPresence(10L, "Salle 2");
        assertEquals("EN_ATTENTE", enAttente.statut());
        assertEquals("Salle 2", enAttente.salle());
        assertEquals(1, notifsEnvoyees.size());
        assertEquals(2L, notifsEnvoyees.get(0).getUtilisateurId());

        // 2. Médecin appelle le patient -> APPELE + notifications à TOUTES ses secrétaires (3 et 4)
        SessionManager.getInstance().ouvrir(new Medecin(
                2L, "Alami", "Sara", "dr.alami", "h", true,
                new Role(2L, Role.MEDECIN, "Médecin", Set.of()), "Ortho"));
        FileAttenteItemDTO appele = service.appelerPatient(10L);
        assertEquals("APPELE", appele.statut());
        assertEquals(3, notifsEnvoyees.size());
        assertEquals(List.of(3L, 4L), notifsEnvoyees.subList(1, 3).stream().map(Notification::getUtilisateurId).toList());

        // 3. Démarrer consultation -> EN_CONSULTATION, puis Clôturer -> CLOTURE
        assertEquals("EN_CONSULTATION", service.demarrerConsultation(10L).statut());
        assertEquals("CLOTURE", service.cloturerPassage(10L).statut());
    }

    private static FileAttenteItemDTO itemCourant(String statut, String salle) {
        LocalDateTime now = LocalDateTime.now();
        return new FileAttenteItemDTO(
                10L, 1L, 2L, "Aya El Mansouri", "Dr. Sara Alami",
                now, now.plusMinutes(30), "Contrôle", statut, salle, now);
    }
}
