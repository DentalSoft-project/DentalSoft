package ma.dentalsoft.service;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.repository.api.ConsultationModuleRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class InMemoryConsultationModuleRepository implements ConsultationModuleRepository {
    private final List<Consultation> consultations = new ArrayList<>();
    private final List<Intervention> interventions = new ArrayList<>();
    private final java.util.Map<Long, String> statutsRdv = new java.util.HashMap<>();
    private long prochainId = 1L;
    private long prochaineInterventionId = 1L;

    public InMemoryConsultationModuleRepository() {
    }

    @Override
    public Consultation inserer(Consultation consultation) {
        consultation.setId(prochainId++);
        consultations.add(consultation);
        return consultation;
    }

    @Override
    public Optional<Consultation> trouverParId(long consultationId) {
        return consultations.stream().filter(item -> item.getId() == consultationId).findFirst();
    }

    @Override
    public Optional<Consultation> trouverParRdv(long rdvId) {
        return consultations.stream()
                .filter(item -> item.getRdvId() != null && item.getRdvId() == rdvId)
                .findFirst();
    }

    @Override
    public List<Consultation> listerParDossier(long dossierId) {
        return consultations.stream().filter(item -> item.getDossierId() == dossierId).toList();
    }

    @Override
    public Consultation changerStatut(long consultationId, String statut, String... statutsAutorises) {
        Consultation consultation = trouverParId(consultationId)
                .orElseThrow(() -> new IllegalArgumentException("Consultation introuvable"));
        if (java.util.Arrays.stream(statutsAutorises).noneMatch(consultation.getStatut()::equals)) {
            throw new IllegalStateException("Transition de statut invalide.");
        }
        consultation.setStatut(statut);
        return consultation;
    }

    @Override
    public Consultation reprendre(long consultationId, long prochainRdvId) {
        Consultation consultation = trouverParId(consultationId)
                .orElseThrow(() -> new IllegalArgumentException("Consultation introuvable"));
        consultation.setRdvId(prochainRdvId);
        consultation.setStatut("EN_COURS");
        return consultation;
    }

    @Override
    public Consultation enregistrerObservation(long consultationId, String observation) {
        Consultation consultation = trouverParId(consultationId)
                .orElseThrow(() -> new IllegalArgumentException("Consultation introuvable"));
        consultation.setObservation(observation);
        return consultation;
    }

    @Override
    public Intervention insererIntervention(Intervention intervention) {
        intervention.setId(prochaineInterventionId++);
        interventions.add(intervention);
        return intervention;
    }

    @Override
    public Intervention modifierIntervention(long consultationId, long interventionId, String dent, int quantite) {
        for (int idx = 0; idx < interventions.size(); idx++) {
            Intervention cur = interventions.get(idx);
            if (cur.getConsultationId() == consultationId && Long.valueOf(interventionId).equals(cur.getId())) {
                Intervention updated = new Intervention(
                        cur.getConsultationId(), cur.getActeId(), cur.getLibelleActeSnapshot(),
                        dent, quantite, cur.getPrixUnitaire());
                updated.setId(cur.getId());
                interventions.set(idx, updated);
                return updated;
            }
        }
        throw new IllegalArgumentException("Intervention introuvable");
    }

    @Override
    public void supprimerIntervention(long consultationId, long interventionId) {
        boolean removed = interventions.removeIf(
                i -> i.getConsultationId() == consultationId && Long.valueOf(interventionId).equals(i.getId()));
        if (!removed) {
            throw new IllegalArgumentException("Intervention introuvable");
        }
    }

    @Override
    public List<Intervention> listerInterventions(long consultationId) {
        return interventions.stream()
                .filter(item -> item.getConsultationId() == consultationId)
                .toList();
    }

    @Override
    public BigDecimal calculerTotal(long consultationId) {
        return listerInterventions(consultationId).stream()
                .map(Intervention::getSousTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void definirStatutRdv(long rdvId, String statut) {
        statutsRdv.put(rdvId, statut);
    }

    @Override
    public Optional<String> trouverStatutRdv(long rdvId) {
        return Optional.ofNullable(statutsRdv.get(rdvId));
    }
}
