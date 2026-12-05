package ma.dentalsoft.service;

import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.repository.api.ActeCatalogueRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class InMemoryActeCatalogueRepository implements ActeCatalogueRepository {
    private final List<Acte> actes = new ArrayList<>();
    private long prochainId = 2L;

    public InMemoryActeCatalogueRepository() {
        actes.add(new Acte(1L, "Détartrage", "Prévention", "Nettoyage professionnel",
                new BigDecimal("450.00"), true));
    }

    @Override
    public List<Acte> listerTous() {
        return List.copyOf(actes);
    }

    @Override
    public List<Acte> listerActifs() {
        return actes.stream().filter(Acte::isActif).toList();
    }

    @Override
    public Optional<Acte> trouverParId(long acteId) {
        return actes.stream().filter(acte -> acte.getId() == acteId).findFirst();
    }

    @Override
    public Acte inserer(Acte acte) {
        Acte ajoute = new Acte(prochainId++, acte.getLibelle(), acte.getCategorie(),
                acte.getDescription(), acte.getPrix(), true);
        actes.add(ajoute);
        return ajoute;
    }

    @Override
    public Acte modifier(Acte acte) {
        int index = indexParId(acte.getId());
        actes.set(index, acte);
        return acte;
    }

    @Override
    public Acte changerDisponibilite(long acteId, boolean actif) {
        int index = indexParId(acteId);
        Acte acte = actes.get(index);
        Acte modifie = new Acte(acte.getId(), acte.getLibelle(), acte.getCategorie(),
                acte.getDescription(), acte.getPrix(), actif);
        actes.set(index, modifie);
        return modifie;
    }

    private int indexParId(long acteId) {
        for (int index = 0; index < actes.size(); index++) {
            if (actes.get(index).getId() == acteId) {
                return index;
            }
        }
        throw new IllegalArgumentException("Acte introuvable : " + acteId);
    }
}
