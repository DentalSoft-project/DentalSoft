package ma.dentalsoft.service;

import ma.dentalsoft.config.TransactionManager;
import ma.dentalsoft.domain.CertificatMedical;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.StatutDocumentMedical;
import ma.dentalsoft.dto.CertificatMedicalDTO;
import ma.dentalsoft.dto.CertificatMedicalSaisieDTO;
import ma.dentalsoft.repository.api.CertificatMedicalRepository;
import ma.dentalsoft.repository.api.ConsultationModuleRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCertificatMedicalRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcConsultationModuleRepository;
import ma.dentalsoft.security.SessionManager;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

public final class CertificatMedicalService implements ma.dentalsoft.service.api.CertificatMedicalService {
    private final CertificatMedicalRepository certificats;
    private final ConsultationModuleRepository consultations;
    private final TransactionManager transactions;

    public CertificatMedicalService() {
        this(new JdbcCertificatMedicalRepository(), new JdbcConsultationModuleRepository(),
                new TransactionManager());
    }

    public CertificatMedicalService(
            CertificatMedicalRepository certificats,
            ConsultationModuleRepository consultations,
            TransactionManager transactions
    ) {
        this.certificats = Objects.requireNonNull(certificats, "certificats");
        this.consultations = Objects.requireNonNull(consultations, "consultations");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    public CertificatMedicalDTO creer(CertificatMedicalSaisieDTO saisie) throws SQLException {
        verifierMedecin();
        verifierSaisie(saisie);
        Consultation consultation = verifierConsultation(saisie.consultationId(), null);
        int duree = calculerDuree(saisie.dateDebut(), saisie.dateFin());
        return transactions.execute(connection -> {
            CertificatMedical nouveau = new CertificatMedical(
                    null, consultation.getDossierId(), consultation.getId(), LocalDate.now(),
                    saisie.dateDebut(), saisie.dateFin(), duree,
                    saisie.motif().trim(), normaliserNote(saisie.noteMedecin()),
                    StatutDocumentMedical.ACTIF, null, medecinConnecteId(), null);
            return versDTO(certificats.inserer(connection, nouveau));
        });
    }

    public CertificatMedicalDTO trouverParId(long certificatId) throws SQLException {
        verifierMedecin();
        verifierId(certificatId, "certificat");
        return transactions.execute(connection -> {
            CertificatMedical certificat = certificats.trouverParId(connection, certificatId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Certificat introuvable : " + certificatId));
            verifierConsultation(certificat.consultationId(), certificat.dossierId());
            return versDTO(certificat);
        });
    }

    public List<CertificatMedicalDTO> listerParDossier(long dossierId) throws SQLException {
        verifierMedecin();
        verifierId(dossierId, "dossier");
        return transactions.execute(connection -> {
            java.util.ArrayList<CertificatMedicalDTO> resultat = new java.util.ArrayList<>();
            for (CertificatMedical certificat : certificats.listerParDossier(connection, dossierId)) {
                if (estDuMedecinConnecte(certificat.consultationId(), certificat.dossierId())) {
                    resultat.add(versDTO(certificat));
                }
            }
            return List.copyOf(resultat);
        });
    }

    public List<CertificatMedicalDTO> listerParConsultation(long consultationId) throws SQLException {
        verifierMedecin();
        verifierId(consultationId, "consultation");
        verifierConsultation(consultationId, null);
        return transactions.execute(connection -> certificats.listerParConsultation(connection, consultationId)
                .stream().map(CertificatMedicalService::versDTO).toList());
    }

    public CertificatMedicalDTO modifier(long certificatId, CertificatMedicalSaisieDTO saisie)
            throws SQLException {
        verifierMedecin();
        verifierId(certificatId, "certificat");
        verifierSaisie(saisie);
        int duree = calculerDuree(saisie.dateDebut(), saisie.dateFin());
        return transactions.execute(connection -> {
            CertificatMedical existant = certificats.trouverParId(connection, certificatId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Certificat introuvable : " + certificatId));
            if (existant.statut() != StatutDocumentMedical.ACTIF) {
                throw new IllegalStateException("Un certificat annulé ne peut pas être modifié.");
            }
            if (!existant.consultationId().equals(saisie.consultationId())) {
                throw new IllegalArgumentException("La consultation d'un certificat ne peut pas être changée.");
            }
            verifierConsultation(existant.consultationId(), existant.dossierId());
            CertificatMedical modifie = new CertificatMedical(
                    existant.id(), existant.dossierId(), existant.consultationId(), existant.dateEmission(),
                    saisie.dateDebut(), saisie.dateFin(), duree, saisie.motif().trim(),
                    normaliserNote(saisie.noteMedecin()), existant.statut(), null, existant.creePar(),
                    medecinConnecteId());
            return versDTO(certificats.modifier(connection, modifie));
        });
    }

    public CertificatMedicalDTO annuler(long certificatId, String motif) throws SQLException {
        verifierMedecin();
        verifierId(certificatId, "certificat");
        String raison = normaliserObligatoire(motif, "Le motif d'annulation est obligatoire.");
        if (raison.length() > 500) {
            throw new IllegalArgumentException("Le motif d'annulation ne peut dépasser 500 caractères.");
        }
        return transactions.execute(connection -> {
            CertificatMedical certificat = certificats.trouverParId(connection, certificatId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Certificat introuvable : " + certificatId));
            verifierConsultation(certificat.consultationId(), certificat.dossierId());
            return versDTO(certificats.annuler(
                    connection, certificatId, raison, medecinConnecteId()));
        });
    }

    static int calculerDuree(LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut == null || dateFin == null || dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException("La date de fin doit être égale ou postérieure à la date de début.");
        }
        long duree = ChronoUnit.DAYS.between(dateDebut, dateFin) + 1;
        if (duree > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("La durée du certificat dépasse la limite autorisée.");
        }
        return (int) duree;
    }

    private void verifierSaisie(CertificatMedicalSaisieDTO saisie) {
        if (saisie == null || saisie.consultationId() == null || saisie.consultationId() <= 0) {
            throw new IllegalArgumentException("La consultation du certificat est obligatoire.");
        }
        normaliserObligatoire(saisie.motif(), "Le motif du certificat est obligatoire.");
        if (saisie.motif().trim().length() > 5000) {
            throw new IllegalArgumentException("Le motif du certificat ne peut dépasser 5000 caractères.");
        }
        if (saisie.noteMedecin() != null && saisie.noteMedecin().length() > 10000) {
            throw new IllegalArgumentException("La note du médecin ne peut dépasser 10000 caractères.");
        }
        calculerDuree(saisie.dateDebut(), saisie.dateFin());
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
            throw new IllegalStateException("La consultation ne correspond pas au dossier du certificat.");
        }
        if ("ANNULEE".equals(consultation.getStatut())) {
            throw new IllegalStateException("Un certificat ne peut pas être lié à une consultation annulée.");
        }
        return consultation;
    }

    private void verifierMedecin() {
        if (!SessionManager.hasAccess("MEDECIN")) {
            throw new SecurityException("La gestion des certificats médicaux est réservée au médecin.");
        }
        if (SessionManager.getCurrentMedecinId() == null || SessionManager.getCurrentMedecinId() <= 0) {
            throw new SecurityException("La session médecin ne contient pas d'identifiant valide.");
        }
    }

    private Long medecinConnecteId() {
        return SessionManager.getCurrentMedecinId();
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

    private String normaliserNote(String note) {
        return note == null ? null : note.trim();
    }

    private static CertificatMedicalDTO versDTO(CertificatMedical certificat) {
        return new CertificatMedicalDTO(certificat.id(), certificat.dossierId(),
                certificat.consultationId(), certificat.dateEmission(), certificat.dateDebut(),
                certificat.dateFin(), certificat.dureeJours(), certificat.motif(),
                certificat.noteMedecin(), certificat.statut(), certificat.motifAnnulation());
    }
}
