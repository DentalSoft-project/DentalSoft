package ma.dentalsoft.service;

import ma.dentalsoft.config.TransactionManager;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Ordonnance;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Prescription;
import ma.dentalsoft.domain.StatutDocumentMedical;
import ma.dentalsoft.dto.OrdonnanceDTO;
import ma.dentalsoft.dto.OrdonnanceDemandeDTO;
import ma.dentalsoft.dto.PrescriptionDTO;
import ma.dentalsoft.dto.PrescriptionSaisieDTO;
import ma.dentalsoft.repository.api.ConsultationModuleRepository;
import ma.dentalsoft.repository.api.OrdonnanceMedicamentRepository;
import ma.dentalsoft.repository.api.OrdonnanceRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcConsultationModuleRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcOrdonnanceMedicamentRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcOrdonnanceRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OrdonnanceService implements ma.dentalsoft.service.api.OrdonnanceService {
    private static final int NOMBRE_MAX_PRESCRIPTIONS = 50;

    private final OrdonnanceRepository ordonnances;
    private final OrdonnanceMedicamentRepository medicaments;
    private final ConsultationModuleRepository consultations;
    private final TransactionManager transactions;

    public OrdonnanceService() {
        this(new JdbcOrdonnanceRepository(), new JdbcOrdonnanceMedicamentRepository(),
                new JdbcConsultationModuleRepository(), new TransactionManager());
    }

    public OrdonnanceService(
            OrdonnanceRepository ordonnances,
            OrdonnanceMedicamentRepository medicaments,
            ConsultationModuleRepository consultations,
            TransactionManager transactions
    ) {
        this.ordonnances = Objects.requireNonNull(ordonnances, "ordonnances");
        this.medicaments = Objects.requireNonNull(medicaments, "medicaments");
        this.consultations = Objects.requireNonNull(consultations, "consultations");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    public OrdonnanceDTO creer(OrdonnanceDemandeDTO demande) throws SQLException {
        verifierMedecin(Permission.ORDONNANCES_CREER);
        verifierDemande(demande == null ? null : demande.prescriptions());
        if (demande.consultationId() == null || demande.consultationId() <= 0) {
            throw new IllegalArgumentException("La consultation de l'ordonnance est obligatoire.");
        }
        Consultation consultation = verifierConsultation(demande.consultationId(), null);
        LocalDate date = demande.dateOrdonnance() == null ? LocalDate.now() : demande.dateOrdonnance();
        return transactions.execute(connection -> {
            List<Prescription> lignes = construirePrescriptions(connection, demande.prescriptions());
                Ordonnance nouvelle = new Ordonnance(null, consultation.getDossierId(), consultation.getId(),
                        date, StatutDocumentMedical.ACTIF, null, medecinConnecteId(),
                    null, lignes);
            return versDTO(ordonnances.inserer(connection, nouvelle));
        });
    }

    public OrdonnanceDTO trouverParId(long ordonnanceId) throws SQLException {
        verifierMedecin(Permission.ORDONNANCES_CONSULTER);
        verifierId(ordonnanceId, "ordonnance");
        return transactions.execute(connection -> {
            Ordonnance ordonnance = ordonnances.trouverParId(connection, ordonnanceId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Ordonnance introuvable : " + ordonnanceId));
            verifierConsultation(ordonnance.consultationId(), ordonnance.dossierId());
            return versDTO(ordonnance);
        });
    }

    public List<OrdonnanceDTO> listerParDossier(long dossierId) throws SQLException {
        boolean lectureSecretaire = estSecretaireLectureSeule();
        if (!lectureSecretaire) {
            verifierMedecin(Permission.ORDONNANCES_CONSULTER);
        }
        verifierId(dossierId, "dossier");
        return transactions.execute(connection -> {
            List<OrdonnanceDTO> resultat = new ArrayList<>();
            for (Ordonnance ordonnance : ordonnances.listerParDossier(connection, dossierId)) {
                if (lectureSecretaire) {
                    resultat.add(versDTO(ordonnance));
                } else {
                    try {
                        if (estDuMedecinConnecte(ordonnance.consultationId(), ordonnance.dossierId())) {
                            resultat.add(versDTO(ordonnance));
                        }
                    } catch (RuntimeException ignored) {
                        // Ne pas bloquer l'affichage des autres ordonnances du dossier
                    }
                }
            }
            return List.copyOf(resultat);
        });
    }

    private boolean estSecretaireLectureSeule() {
        var session = ma.dentalsoft.session.SessionManager.getInstance();
        return session.aLeRole(ma.dentalsoft.domain.Role.SECRETAIRE)
                && session.peut(Permission.PATIENTS_CONSULTER);
    }

    public List<OrdonnanceDTO> listerParConsultation(long consultationId) throws SQLException {
        verifierMedecin(Permission.ORDONNANCES_CONSULTER);
        verifierId(consultationId, "consultation");
        verifierConsultation(consultationId, null);
        return transactions.execute(connection -> ordonnances.listerParConsultation(connection, consultationId)
                .stream().map(OrdonnanceService::versDTO).toList());
    }

    public OrdonnanceDTO modifier(
            long ordonnanceId, LocalDate dateOrdonnance, List<PrescriptionSaisieDTO> lignes
    ) throws SQLException {
        verifierMedecin(Permission.ORDONNANCES_MODIFIER);
        verifierId(ordonnanceId, "ordonnance");
        verifierDemande(lignes);
        LocalDate date = dateOrdonnance == null ? LocalDate.now() : dateOrdonnance;
        return transactions.execute(connection -> {
            Ordonnance existante = ordonnances.trouverParId(connection, ordonnanceId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Ordonnance introuvable : " + ordonnanceId));
            if (existante.statut() != StatutDocumentMedical.ACTIF) {
                throw new IllegalStateException("Une ordonnance annulée ne peut pas être modifiée.");
            }
            verifierConsultation(existante.consultationId(), existante.dossierId());
            List<Prescription> prescriptions = construirePrescriptions(connection, lignes);
            Ordonnance modifiee = new Ordonnance(existante.id(), existante.dossierId(),
                    existante.consultationId(), date, existante.statut(), null,
                    existante.creePar(), medecinConnecteId(), prescriptions);
            return versDTO(ordonnances.modifier(connection, modifiee));
        });
    }

    public OrdonnanceDTO annuler(long ordonnanceId, String motif) throws SQLException {
        verifierMedecin(Permission.ORDONNANCES_ARCHIVER);
        verifierId(ordonnanceId, "ordonnance");
        String raison = normaliserObligatoire(motif, "Le motif d'annulation est obligatoire.");
        if (raison.length() > 500) {
            throw new IllegalArgumentException("Le motif d'annulation ne peut dépasser 500 caractères.");
        }
        return transactions.execute(connection -> {
            Ordonnance ordonnance = ordonnances.trouverParId(connection, ordonnanceId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Ordonnance introuvable : " + ordonnanceId));
            verifierConsultation(ordonnance.consultationId(), ordonnance.dossierId());
            return versDTO(ordonnances.annuler(
                    connection, ordonnanceId, raison, medecinConnecteId()));
        });
    }

    private List<Prescription> construirePrescriptions(
            java.sql.Connection connection, List<PrescriptionSaisieDTO> saisies
    ) throws SQLException {
        List<Prescription> resultat = new ArrayList<>(saisies.size());
        for (PrescriptionSaisieDTO saisie : saisies) {
            var medicament = medicaments.trouverParId(connection, saisie.medicamentId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Médicament introuvable : " + saisie.medicamentId()));
            if (!medicament.actif()) {
                throw new IllegalStateException(
                        "Le médicament « " + medicament.nom() + " » est archivé.");
            }
            resultat.add(new Prescription(null, medicament.id(), medicament.nom(),
                    medicament.forme(), medicament.dosage(), saisie.posologie().trim(),
                    saisie.quantite(), saisie.dureeJours(),
                    saisie.instructions() == null ? "" : saisie.instructions().trim()));
        }
        return List.copyOf(resultat);
    }

    private Consultation verifierConsultation(long consultationId, Long dossierAttendu) throws SQLException {
        Consultation consultation = chargerConsultation(consultationId, dossierAttendu);
        if (!medecinConnecteId().equals(consultation.getMedecinId())) {
            throw new SecurityException("Le médecin connecté ne peut gérer que ses propres consultations.");
        }
        return consultation;
    }

    private boolean estDuMedecinConnecte(long consultationId, Long dossierAttendu) throws SQLException {
        Consultation consultation = chargerConsultation(consultationId, dossierAttendu);
        return medecinConnecteId().equals(consultation.getMedecinId());
    }

    private Consultation chargerConsultation(long consultationId, Long dossierAttendu) throws SQLException {
        Consultation consultation = consultations.trouverParId(consultationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Consultation introuvable : " + consultationId));
        if (dossierAttendu != null && !dossierAttendu.equals(consultation.getDossierId())) {
            throw new IllegalStateException("La consultation ne correspond pas au dossier du document.");
        }
        if ("ANNULEE".equals(consultation.getStatut())) {
            throw new IllegalStateException("Un document médical ne peut pas être lié à une consultation annulée.");
        }
        if (!"TERMINEE".equals(consultation.getStatut()) && !"CLOTURE".equals(consultation.getStatut())) {
            throw new IllegalStateException(
                    "L'ordonnance ne peut être rédigée qu'après la clôture de la consultation.");
        }
        return consultation;
    }

    private void verifierDemande(List<PrescriptionSaisieDTO> saisies) {
        if (saisies == null || saisies.isEmpty()) {
            throw new IllegalArgumentException("Une ordonnance doit contenir au moins un médicament.");
        }
        if (saisies.size() > NOMBRE_MAX_PRESCRIPTIONS) {
            throw new IllegalArgumentException("Une ordonnance ne peut dépasser 50 lignes.");
        }
        for (PrescriptionSaisieDTO saisie : saisies) {
            if (saisie == null || saisie.medicamentId() == null || saisie.medicamentId() <= 0) {
                throw new IllegalArgumentException("Chaque prescription doit désigner un médicament valide.");
            }
            normaliserObligatoire(saisie.posologie(), "La posologie est obligatoire.");
            if (saisie.posologie().trim().length() > 200) {
                throw new IllegalArgumentException("La posologie ne peut dépasser 200 caractères.");
            }
            if (saisie.quantite() <= 0 || saisie.dureeJours() <= 0) {
                throw new IllegalArgumentException("La quantité et la durée doivent être positives.");
            }
            if (saisie.instructions() != null && saisie.instructions().trim().length() > 500) {
                throw new IllegalArgumentException("Les instructions ne peuvent dépasser 500 caractères.");
            }
        }
    }

    private void verifierMedecin(Permission permission) {
        ma.dentalsoft.domain.Utilisateur utilisateur =
                ma.dentalsoft.session.SessionManager.getInstance().getUtilisateur();
        if (utilisateur == null || !ma.dentalsoft.domain.Role.MEDECIN.equals(utilisateur.getRole().getCode())) {
            throw new SecurityException("La gestion des ordonnances est réservée au médecin.");
        }
        if (utilisateur.getIdUtilisateur() == null || utilisateur.getIdUtilisateur() <= 0) {
            throw new SecurityException("La session médecin ne contient pas d'identifiant valide.");
        }
        ma.dentalsoft.session.SessionManager.getInstance().exiger(permission);
    }

    private Long medecinConnecteId() {
        ma.dentalsoft.domain.Utilisateur utilisateur =
                ma.dentalsoft.session.SessionManager.getInstance().getUtilisateur();
        return utilisateur == null || !ma.dentalsoft.domain.Role.MEDECIN.equals(utilisateur.getRole().getCode())
                ? null : utilisateur.getIdUtilisateur();
    }

    private void verifierId(long id, String type) {
        if (id <= 0) {
            throw new IllegalArgumentException("Identifiant " + type + " invalide.");
        }
    }

    private String normaliserObligatoire(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return valeur.trim();
    }

    private static OrdonnanceDTO versDTO(Ordonnance ordonnance) {
        List<PrescriptionDTO> prescriptions = ordonnance.prescriptions().stream()
                .map(p -> new PrescriptionDTO(p.id(), p.medicamentId(), p.nomMedicament(),
                        p.forme(), p.dosage(), p.posologie(), p.quantite(), p.dureeJours(),
                        p.instructions()))
                .toList();
        return new OrdonnanceDTO(ordonnance.id(), ordonnance.dossierId(), ordonnance.consultationId(),
                ordonnance.dateOrdonnance(), ordonnance.statut(), ordonnance.motifAnnulation(), prescriptions);
    }
}
