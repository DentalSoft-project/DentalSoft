package ma.dentalsoft.service;

import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.PatientDossierDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.RendezVousRepository;
import ma.dentalsoft.service.impl.RendezVousServiceImpl;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AccesRefuseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RendezVousServiceImplTest {

    private final SessionManager session = SessionManager.getInstance();
    private FakeRendezVousRepository repository;
    private RendezVousServiceImpl service;

    @BeforeEach
    void setUp() {
        session.fermer();
        Role role = new Role(2L, Role.MEDECIN, "Médecin", Set.of(
                Permission.RDV_CONSULTER,
                Permission.RDV_CREER,
                Permission.RDV_MODIFIER,
                Permission.AGENDA_CONSULTER,
                Permission.AGENDA_CREER,
                Permission.AGENDA_SUPPRIMER));
        session.ouvrir(new Medecin(2L, "Alami", "Sara", "dr.alami", "hash", true, role, "Orthodontie"));

        repository = new FakeRendezVousRepository();
        Connection fakeConnection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("isClosed".equals(method.getName())) {
                        return false;
                    }
                    return null;
                });
        service = new RendezVousServiceImpl(repository) {
            @Override
            protected Connection ouvrirConnexion() {
                return fakeConnection;
            }
        };
    }

    @AfterEach
    void tearDown() {
        session.fermer();
    }

    @Test
    void planifierCreeUnRdvQuandLeCreneauEstLibre() throws Exception {
        LocalDate demain = LocalDate.now().plusDays(1);
        RendezVous rdv = new RendezVous();
        rdv.setDossierId(10L);
        rdv.setMedecinId(2L);
        rdv.setDebut(LocalDateTime.of(demain, LocalTime.of(9, 0)));
        rdv.setFin(LocalDateTime.of(demain, LocalTime.of(9, 30)));
        rdv.setMotif("Contrôle");

        RendezVous cree = service.planifier(rdv, 2L);

        assertNotNull(cree.getId());
        assertEquals("PLANIFIE", cree.getStatut());
    }

    @Test
    void planifierRefuseUnCreneauDejaOccupeOuJourIndisponible() throws Exception {
        LocalDate demain = LocalDate.now().plusDays(1);
        RendezVous premier = new RendezVous();
        premier.setDossierId(10L);
        premier.setMedecinId(2L);
        premier.setDebut(LocalDateTime.of(demain, LocalTime.of(10, 0)));
        premier.setFin(LocalDateTime.of(demain, LocalTime.of(10, 30)));
        service.planifier(premier, 2L);

        RendezVous chevauchant = new RendezVous();
        chevauchant.setDossierId(11L);
        chevauchant.setMedecinId(2L);
        chevauchant.setDebut(LocalDateTime.of(demain, LocalTime.of(10, 15)));
        chevauchant.setFin(LocalDateTime.of(demain, LocalTime.of(10, 45)));

        assertThrows(ValidationException.class, () -> service.planifier(chevauchant, 2L));

        LocalDate jourBloque = demain.plusDays(1);
        service.ajouterJourIndisponible(2L, jourBloque, "Congé");

        RendezVous surJourBloque = new RendezVous();
        surJourBloque.setDossierId(11L);
        surJourBloque.setMedecinId(2L);
        surJourBloque.setDebut(LocalDateTime.of(jourBloque, LocalTime.of(11, 0)));
        surJourBloque.setFin(LocalDateTime.of(jourBloque, LocalTime.of(11, 30)));

        assertThrows(ValidationException.class, () -> service.planifier(surJourBloque, 2L));
    }

    @Test
    void deplacerEtCalculerCreneauxRespectentLesConflitsEtPermissions() throws Exception {
        LocalDate demain = LocalDate.now().plusDays(2);
        RendezVous rdv = new RendezVous();
        rdv.setDossierId(10L);
        rdv.setMedecinId(2L);
        rdv.setDebut(LocalDateTime.of(demain, LocalTime.of(9, 0)));
        rdv.setFin(LocalDateTime.of(demain, LocalTime.of(9, 30)));
        service.planifier(rdv, 2L);

        List<CreneauDisponibleDTO> creneaux = service.getCreneauxDisponibles(2L, demain);
        assertEquals(19, creneaux.size());
        assertFalse(creneaux.stream().anyMatch(c -> c.getDebut().toLocalTime().equals(LocalTime.of(9, 0))));

        service.deplacerRendezVous(
                rdv.getId(),
                LocalDateTime.of(demain, LocalTime.of(14, 0)),
                LocalDateTime.of(demain, LocalTime.of(14, 30)));

        List<CreneauDisponibleDTO> apresDeplacement = service.getCreneauxDisponibles(2L, demain);
        assertTrue(apresDeplacement.stream().anyMatch(c -> c.getDebut().toLocalTime().equals(LocalTime.of(9, 0))));
        assertFalse(apresDeplacement.stream().anyMatch(c -> c.getDebut().toLocalTime().equals(LocalTime.of(14, 0))));

        session.fermer();
        assertThrows(AccesRefuseException.class,
                () -> service.getCreneauxDisponibles(2L, demain));
    }

    private static final class FakeRendezVousRepository implements RendezVousRepository {
        private final List<RendezVous> rdvs = new ArrayList<>();
        private final List<JourIndisponibleDTO> indisponibles = new ArrayList<>();
        private long seq = 1L;

        @Override
        public RendezVous inserer(Connection cn, RendezVous rdv) {
            rdv.setId(seq++);
            rdvs.add(rdv);
            return rdv;
        }

        @Override
        public Optional<RendezVous> trouverParId(Connection cn, Long rdvId) {
            return rdvs.stream().filter(r -> r.getId().equals(rdvId)).findFirst();
        }

        @Override
        public boolean existeConflit(Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin) {
            return rdvs.stream().anyMatch(r -> r.getMedecinId().equals(medecinId)
                    && !"ANNULE".equals(r.getStatut())
                    && r.getDebut().isBefore(fin)
                    && r.getFin().isAfter(debut));
        }

        @Override
        public boolean existeConflitExcluantRdv(
                Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin, Long rdvExcluId) {
            return rdvs.stream().anyMatch(r -> r.getMedecinId().equals(medecinId)
                    && !r.getId().equals(rdvExcluId)
                    && !"ANNULE".equals(r.getStatut())
                    && r.getDebut().isBefore(fin)
                    && r.getFin().isAfter(debut));
        }

        @Override
        public List<RendezVousRow> rechercherParPeriode(
                Connection cn, Long medecinId, LocalDate dateDebut, LocalDate dateFin) {
            return rdvs.stream()
                    .filter(r -> r.getMedecinId().equals(medecinId)
                            && !r.getDebut().toLocalDate().isBefore(dateDebut)
                            && !r.getDebut().toLocalDate().isAfter(dateFin))
                    .map(r -> new RendezVousRow(
                            r.getId(), r.getDossierId(), r.getMedecinId(),
                            "Patient", "Test", "Alami",
                            r.getDebut(), r.getFin(), r.getMotif(), r.getStatut()))
                    .toList();
        }

        @Override
        public List<RendezVousRow> rechercherParPatient(Connection cn, Long dossierId) {
            return List.of();
        }

        @Override
        public void mettreAJourStatut(Connection cn, Long rdvId, String nouveauStatut) {
            trouverParId(cn, rdvId).ifPresent(r -> r.setStatut(nouveauStatut));
        }

        @Override
        public void deplacer(
                Connection cn, Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin, Long modifiePar) {
            trouverParId(cn, rdvId).ifPresent(r -> {
                r.setDebut(nouveauDebut);
                r.setFin(nouvelleFin);
            });
        }

        @Override
        public void marquerArrivee(Connection cn, Long rdvId, LocalDateTime arriveeAt) {
            trouverParId(cn, rdvId).ifPresent(r -> {
                r.setArriveeAt(arriveeAt);
                r.setStatut("EN_ATTENTE");
            });
        }

        @Override
        public boolean estJourIndisponible(Connection cn, Long medecinId, LocalDate dateJour) {
            return indisponibles.stream().anyMatch(j -> j.getDateJour().equals(dateJour));
        }

        @Override
        public List<LocalDate> getJoursIndisponibles(Connection cn, Long medecinId, int annee, int mois) {
            return indisponibles.stream().map(JourIndisponibleDTO::getDateJour).toList();
        }

        @Override
        public List<JourIndisponibleDTO> getJoursIndisponiblesDetails(
                Connection cn, Long medecinId, int annee, int mois) {
            return List.copyOf(indisponibles);
        }

        @Override
        public long assurerAgendaMensuel(
                Connection cn, Long medecinId, int annee, int mois, Long utilisateurId) {
            return 1L;
        }

        @Override
        public void insererJourIndisponible(
                Connection cn, long agendaId, LocalDate dateJour, String motif, Long utilisateurId) {
            indisponibles.add(new JourIndisponibleDTO(seq++, agendaId, dateJour, motif));
        }

        @Override
        public void supprimerJourIndisponible(Connection cn, Long jourIndisponibleId) {
            indisponibles.removeIf(j -> j.getId().equals(jourIndisponibleId));
        }

        @Override
        public List<MedecinOptionDTO> listerMedecinsActifs(Connection cn) {
            return List.of(new MedecinOptionDTO(2L, "Alami", "Sara", "Orthodontie"));
        }

        @Override
        public List<PatientDossierDTO> listerPatientsAvecDossier(Connection cn) {
            return List.of(new PatientDossierDTO(1L, 10L, "Bennani", "Youssef", "AB12345", "0600000000"));
        }
    }
}
