package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Antecedent;
import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.domain.Medicament;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcActeRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcAntecedentRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcAssuranceRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcJournalAuditRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcMedicamentRepository;
import ma.dentalsoft.service.api.ActeService;
import ma.dentalsoft.service.api.AntecedentService;
import ma.dentalsoft.service.api.AssuranceService;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.service.api.MedicamentService;
import ma.dentalsoft.service.impl.ActeServiceImpl;
import ma.dentalsoft.service.impl.AntecedentServiceImpl;
import ma.dentalsoft.service.impl.AssuranceServiceImpl;
import ma.dentalsoft.service.impl.JournalAuditServiceImpl;
import ma.dentalsoft.service.impl.MedicamentServiceImpl;
import ma.dentalsoft.ui.components.ScrollablePagePanel;
import ma.dentalsoft.ui.theme.UiColors;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Écran des référentiels : actes, médicaments, antécédents et assurances. */
public class ReferentielsPanel extends JPanel {

    private final JTabbedPane onglets = new JTabbedPane();

    public ReferentielsPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

        add(ScrollablePagePanel.creerEntetePage(
                "Référentiels du cabinet",
                "Catalogue des actes dentaires, médicaments, antécédents et assurances"),
                BorderLayout.NORTH);

        JournalAuditService audit = new JournalAuditServiceImpl(new JdbcJournalAuditRepository());

        onglets.addTab("Actes",
                new ActesPanel(new ActeServiceImpl(new JdbcActeRepository(), audit)));
        onglets.addTab("Médicaments",
                new MedicamentsPanel(new MedicamentServiceImpl(new JdbcMedicamentRepository(), audit)));
        onglets.addTab("Antécédents",
                new AntecedentsPanel(new AntecedentServiceImpl(new JdbcAntecedentRepository(), audit)));
        onglets.addTab("Assurances",
                new AssurancesPanel(new AssuranceServiceImpl(new JdbcAssuranceRepository(), audit)));
        onglets.addChangeListener(e -> rafraichir());

        add(onglets, BorderLayout.CENTER);
    }

    /** Rafraîchit l'onglet actuellement sélectionné. */
    public void rafraichir() {
        Component selection = onglets.getSelectedComponent();
        if (selection instanceof AbstractCrudPanel<?> panel) {
            panel.rafraichir();
        }
    }

    private static String nz(String s) { return s == null ? "" : s; }

    // ------------------------------------------------------------- Assurances
    private static class AssurancesPanel extends AbstractCrudPanel<Assurance> {
        private final AssuranceService service;

        AssurancesPanel(AssuranceService service) {
            super(new String[]{"ID", "Libellé", "Taux de remboursement (%)"});
            this.service = service;
            rafraichir();
        }

        @Override protected List<Assurance> charger() { return service.lister(); }

        @Override protected Object[] ligne(Assurance a) {
            return new Object[]{a.getId(), a.getLibelle(), a.getTauxRemboursement()};
        }

        @Override protected Assurance saisir(Assurance e) {
            JTextField libelle = new JTextField(e != null ? e.getLibelle() : "");
            JTextField taux = new JTextField(e != null ? e.getTauxRemboursement().toPlainString() : "");

            if (!dialogue(e == null ? "Nouvelle assurance" : "Modifier l'assurance",
                    new String[]{"Libellé :", "Taux de remboursement (0-100) :"},
                    new JComponent[]{libelle, taux})) return null;

            Assurance a = new Assurance();
            a.setId(e != null ? e.getId() : null);
            a.setLibelle(libelle.getText());
            a.setTauxRemboursement(decimal(taux));
            return a;
        }

        @Override protected void creer(Assurance a, Long u) { service.ajouter(a, u); }
        @Override protected void mettreAJour(Assurance a, Long u) { service.modifier(a, u); }
        @Override protected void retirer(Assurance a, Long u) { service.supprimer(a.getId(), u); }
        @Override protected String libelleElement(Assurance a) { return a.getLibelle(); }
    }

    // ------------------------------------------------------------------ Actes
    private static class ActesPanel extends AbstractCrudPanel<Acte> {
        private final ActeService service;

        ActesPanel(ActeService service) {
            super(new String[]{"ID", "Libellé", "Catégorie", "Prix de base (MAD)"});
            this.service = service;
            rafraichir();
        }

        @Override protected List<Acte> charger() { return service.lister(); }

        @Override protected Object[] ligne(Acte a) {
            return new Object[]{a.getId(), a.getLibelle(), a.getCategorie(), a.getPrixBase()};
        }

        @Override protected Acte saisir(Acte e) {
            JTextField libelle = new JTextField(e != null ? e.getLibelle() : "");
            JTextField categorie = new JTextField(e != null ? e.getCategorie() : "");
            JTextField prix = new JTextField(e != null ? e.getPrixBase().toPlainString() : "");

            if (!dialogue(e == null ? "Nouvel acte" : "Modifier l'acte",
                    new String[]{"Libellé :", "Catégorie :", "Prix de base (MAD) :"},
                    new JComponent[]{libelle, categorie, prix})) return null;

            Acte a = new Acte();
            a.setId(e != null ? e.getId() : null);
            a.setLibelle(libelle.getText());
            a.setCategorie(categorie.getText());
            a.setPrixBase(decimal(prix));
            return a;
        }

        @Override protected void creer(Acte a, Long u) { service.ajouter(a, u); }
        @Override protected void mettreAJour(Acte a, Long u) { service.modifier(a, u); }
        @Override protected void retirer(Acte a, Long u) { service.supprimer(a.getId(), u); }
        @Override protected String libelleElement(Acte a) { return a.getLibelle(); }
    }

    // ------------------------------------------------------------ Médicaments
    private static class MedicamentsPanel extends AbstractCrudPanel<Medicament> {
        private final MedicamentService service;

        MedicamentsPanel(MedicamentService service) {
            super(new String[]{"ID", "Nom", "Laboratoire", "Type", "Forme",
                    "Remboursable", "Prix (MAD)", "Description"});
            this.service = service;
            rafraichir();
        }

        @Override protected List<Medicament> charger() { return service.lister(); }

        @Override protected Object[] ligne(Medicament m) {
            return new Object[]{m.getId(), m.getNom(), m.getLaboratoire(), m.getType(), m.getForme(),
                    m.isRemboursable() ? "Oui" : "Non", m.getPrixUnitaire(), m.getDescription()};
        }

        @Override protected Medicament saisir(Medicament e) {
            JTextField nom = new JTextField(e != null ? e.getNom() : "");
            JTextField labo = new JTextField(e != null ? nz(e.getLaboratoire()) : "");
            JTextField type = new JTextField(e != null ? nz(e.getType()) : "");
            JTextField forme = new JTextField(e != null ? nz(e.getForme()) : "");
            JCheckBox rembourse = new JCheckBox("", e != null && e.isRemboursable());
            JTextField prix = new JTextField(e != null ? e.getPrixUnitaire().toPlainString() : "");
            JTextField desc = new JTextField(e != null ? nz(e.getDescription()) : "");

            if (!dialogue(e == null ? "Nouveau médicament" : "Modifier le médicament",
                    new String[]{"Nom :", "Laboratoire :", "Type :", "Forme :", "Remboursable :",
                            "Prix unitaire (MAD) :", "Description :"},
                    new JComponent[]{nom, labo, type, forme, rembourse, prix, desc})) return null;

            Medicament m = new Medicament();
            m.setId(e != null ? e.getId() : null);
            m.setNom(nom.getText());
            m.setLaboratoire(labo.getText().isBlank() ? null : labo.getText().trim());
            m.setType(type.getText().isBlank() ? null : type.getText().trim());
            m.setForme(forme.getText().isBlank() ? null : forme.getText().trim());
            m.setRemboursable(rembourse.isSelected());
            m.setPrixUnitaire(decimal(prix));
            m.setDescription(desc.getText().isBlank() ? null : desc.getText().trim());
            return m;
        }

        @Override protected void creer(Medicament m, Long u) { service.ajouter(m, u); }
        @Override protected void mettreAJour(Medicament m, Long u) { service.modifier(m, u); }
        @Override protected void retirer(Medicament m, Long u) { service.supprimer(m.getId(), u); }
        @Override protected String libelleElement(Medicament m) { return m.getNom(); }
    }

    // ------------------------------------------------------------ Antécédents
    private static class AntecedentsPanel extends AbstractCrudPanel<Antecedent> {
        private final AntecedentService service;

        AntecedentsPanel(AntecedentService service) {
            super(new String[]{"ID", "Nom", "Catégorie", "Niveau de risque"});
            this.service = service;
            rafraichir();
        }

        @Override protected List<Antecedent> charger() { return service.lister(); }

        @Override protected Object[] ligne(Antecedent a) {
            return new Object[]{a.getId(), a.getNom(), a.getCategorie(), a.getNiveauRisque()};
        }

        @Override protected Antecedent saisir(Antecedent e) {
            JTextField nom = new JTextField(e != null ? e.getNom() : "");
            JTextField categorie = new JTextField(e != null ? e.getCategorie() : "");
            JComboBox<String> niveau = new JComboBox<>(new String[]{"FAIBLE", "MOYEN", "ELEVE"});
            if (e != null) niveau.setSelectedItem(e.getNiveauRisque());

            if (!dialogue(e == null ? "Nouvel antécédent" : "Modifier l'antécédent",
                    new String[]{"Nom :", "Catégorie :", "Niveau de risque :"},
                    new JComponent[]{nom, categorie, niveau})) return null;

            Antecedent a = new Antecedent();
            a.setId(e != null ? e.getId() : null);
            a.setNom(nom.getText());
            a.setCategorie(categorie.getText());
            a.setNiveauRisque((String) niveau.getSelectedItem());
            return a;
        }

        @Override protected void creer(Antecedent a, Long u) { service.ajouter(a, u); }
        @Override protected void mettreAJour(Antecedent a, Long u) { service.modifier(a, u); }
        @Override protected void retirer(Antecedent a, Long u) { service.supprimer(a.getId(), u); }
        @Override protected String libelleElement(Antecedent a) { return a.getNom(); }
    }
}
