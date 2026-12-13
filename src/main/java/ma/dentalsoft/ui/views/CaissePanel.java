package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Écran Swing M6 : synthèse de caisse par période (RG-12), graphique récapitulatif,
 * suivi des impayés et export/impression du rapport de caisse (F12.3, F12.4).
 */
public class CaissePanel extends JPanel {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Color COULEUR_DANGER = new Color(0xA52331);
    private static final Color COULEUR_SUCCES = new Color(0x086A58);

    private final CaisseController controller;

    private final JButton boutonActualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
    private final JButton boutonExporterCsv = ButtonFactory.create("Exporter CSV", ButtonStyles.SECONDARY);
    private final JButton boutonImprimer = ButtonFactory.create("Imprimer rapport", ButtonStyles.PRIMARY);

    private final JComboBox<String> presetPeriode = new JComboBox<>(
            new String[]{"Ce mois", "Aujourd'hui", "7 derniers jours", "Personnalisée"});
    private final JTextField champDebut = new JTextField(10);
    private final JTextField champFin = new JTextField(10);
    private final JButton boutonAppliquer = ButtonFactory.create("Appliquer", ButtonStyles.PRIMARY);

    private final JLabel kpiRecettes = creerValeurKpi();
    private final JLabel kpiCharges = creerValeurKpi();
    private final JLabel kpiSolde = creerValeurKpi();
    private final JLabel kpiImpayes = creerValeurKpi();

    private final GraphiqueCaissePanel graphiquePanel = new GraphiqueCaissePanel();
    private final ImpayesTableModel modeleImpayes = new ImpayesTableModel();
    private final JTable tableImpayes = new JTable(modeleImpayes);
    private final JLabel bandeauEtat = new JLabel(" ");

    private StatistiqueDTO derniereSynthese;
    private List<FactureDTO> facturesImpayees = List.of();
    private boolean chargementEnCours;

    public CaissePanel(CaisseController controller) {
        this.controller = Objects.requireNonNull(controller, "controller est obligatoire");
        construireInterface();
        appliquerPreset("Ce mois");
        configurerEvenements();
        chargerSynthese();
    }

    private void construireInterface() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(new EmptyBorder(18, 20, 16, 20));

        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        haut.add(creerEntete());
        haut.add(Box.createVerticalStrut(12));
        haut.add(creerBarrePeriode());
        haut.add(Box.createVerticalStrut(12));
        haut.add(creerCartesKpi());
        add(haut, BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout(0, 12));
        centre.setOpaque(false);
        centre.add(creerCarteGraphique(), BorderLayout.NORTH);
        centre.add(creerCarteImpayes(), BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);

        bandeauEtat.setFont(UiTypography.caption());
        bandeauEtat.setForeground(UiColors.SECONDARY);
        bandeauEtat.setBorder(new EmptyBorder(4, 2, 0, 2));
        add(bandeauEtat, BorderLayout.SOUTH);
    }

    private JPanel creerEntete() {
        JPanel entete = new JPanel(new BorderLayout(12, 0));
        entete.setOpaque(false);

        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        JLabel titre = new JLabel("Caisse et synthèse financière");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Recettes issues des paiements, charges du cabinet et solde par période (RG-12)");
        sousTitre.setFont(UiTypography.caption());
        sousTitre.setForeground(UiColors.SECONDARY);
        titres.add(titre);
        titres.add(Box.createVerticalStrut(2));
        titres.add(sousTitre);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(boutonActualiser);
        actions.add(boutonExporterCsv);
        actions.add(boutonImprimer);

        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);
        return entete;
    }

    private CardPanel creerBarrePeriode() {
        CardPanel barre = new CardPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        barre.setBorder(new EmptyBorder(6, 12, 6, 12));

        presetPeriode.setPreferredSize(new Dimension(150, 32));
        champDebut.setPreferredSize(new Dimension(105, 32));
        champFin.setPreferredSize(new Dimension(105, 32));
        champDebut.setToolTipText("Format jj/mm/aaaa");
        champFin.setToolTipText("Format jj/mm/aaaa");

        barre.add(new JLabel("Période :"));
        barre.add(presetPeriode);
        barre.add(new JLabel("Du :"));
        barre.add(champDebut);
        barre.add(new JLabel("Au :"));
        barre.add(champFin);
        barre.add(boutonAppliquer);
        return barre;
    }

    private JPanel creerCartesKpi() {
        JPanel grille = new JPanel(new GridLayout(1, 4, 12, 0));
        grille.setOpaque(false);
        grille.add(creerCarteKpi("Recettes (paiements)", kpiRecettes, COULEUR_SUCCES));
        grille.add(creerCarteKpi("Charges de la période", kpiCharges, COULEUR_DANGER));
        grille.add(creerCarteKpi("Solde net (Recettes − Charges)", kpiSolde, UiColors.PRIMARY));
        grille.add(creerCarteKpi("Factures impayées", kpiImpayes, UiColors.WARNING));
        return grille;
    }

    private CardPanel creerCarteKpi(String libelle, JLabel valeur, Color accent) {
        CardPanel carte = new CardPanel(new BorderLayout(0, 6));
        carte.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel lbl = new JLabel(libelle);
        lbl.setFont(UiTypography.caption());
        lbl.setForeground(UiColors.SECONDARY);
        valeur.setForeground(accent);
        carte.add(lbl, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private static JLabel creerValeurKpi() {
        JLabel lbl = new JLabel("—");
        lbl.setFont(UiTypography.bold(17));
        return lbl;
    }

    private CardPanel creerCarteGraphique() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 6));
        carte.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel titre = new JLabel("Répartition financière sur la période");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        carte.add(titre, BorderLayout.NORTH);
        graphiquePanel.setPreferredSize(new Dimension(0, 145));
        carte.add(graphiquePanel, BorderLayout.CENTER);
        return carte;
    }

    private CardPanel creerCarteImpayes() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 8));
        carte.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel titre = new JLabel("Factures validées avec reste à payer");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        carte.add(titre, BorderLayout.NORTH);

        TableStyler.applyTo(tableImpayes);
        tableImpayes.setRowHeight(32);
        tableImpayes.getColumnModel().getColumn(5).setCellRenderer(new ReglementBadgeRenderer());

        JScrollPane scroll = new JScrollPane(tableImpayes);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        carte.add(scroll, BorderLayout.CENTER);
        return carte;
    }

    private void configurerEvenements() {
        presetPeriode.addActionListener(e -> {
            String choix = (String) presetPeriode.getSelectedItem();
            if (choix != null && !"Personnalisée".equals(choix)) {
                appliquerPreset(choix);
                chargerSynthese();
            }
        });
        boutonAppliquer.addActionListener(e -> chargerSynthese());
        boutonActualiser.addActionListener(e -> chargerSynthese());
        boutonExporterCsv.addActionListener(e -> exporterRapportCsv());
        boutonImprimer.addActionListener(e -> imprimerRapport());
    }

    private void appliquerPreset(String preset) {
        LocalDate aujourdHui = LocalDate.now();
        LocalDate debut = switch (preset) {
            case "Aujourd'hui" -> aujourdHui;
            case "7 derniers jours" -> aujourdHui.minusDays(6);
            default -> aujourdHui.withDayOfMonth(1);
        };
        champDebut.setText(FORMAT_DATE.format(debut));
        champFin.setText(FORMAT_DATE.format(aujourdHui));
    }

    public void chargerSynthese() {
        LocalDate debut = parserDate(champDebut.getText());
        LocalDate fin = parserDate(champFin.getText());
        if (debut == null || fin == null) {
            setEtat(EtatEcran.SAISIE_INVALIDE, "Saisissez des dates valides au format jj/mm/aaaa.");
            return;
        }
        if (fin.isBefore(debut)) {
            setEtat(EtatEcran.SAISIE_INVALIDE, "La date de fin doit être postérieure ou égale à la date de début.");
            return;
        }

        setEtat(EtatEcran.CHARGEMENT, "Calcul de la synthèse de caisse...");
        executerAsync(
                () -> new DonneesCaisse(
                        controller.obtenirSynthesePeriode(debut, fin),
                        controller.listerFactures()),
                donnees -> {
                    this.derniereSynthese = donnees.synthese();
                    this.facturesImpayees = filtrerImpayees(donnees.factures());
                    afficherDonnees();
                    setEtat(EtatEcran.SUCCES,
                            "Synthèse du " + FORMAT_DATE.format(debut) + " au " + FORMAT_DATE.format(fin) + " chargée.");
                },
                () -> setEtat(EtatEcran.ERREUR, "Impossible de charger la synthèse de caisse."));
    }

    private List<FactureDTO> filtrerImpayees(List<FactureDTO> factures) {
        if (factures == null) {
            return List.of();
        }
        List<FactureDTO> resultat = new ArrayList<>();
        for (FactureDTO f : factures) {
            if ("VALIDEE".equals(f.statut())
                    && f.reste() != null
                    && f.reste().compareTo(BigDecimal.ZERO) > 0) {
                resultat.add(f);
            }
        }
        return resultat;
    }

    private void afficherDonnees() {
        if (derniereSynthese == null) {
            return;
        }
        kpiRecettes.setText(formaterMontant(derniereSynthese.totalRecettes()));
        if (derniereSynthese.totalCharges() == null) {
            kpiCharges.setText("Réservé au médecin");
            kpiCharges.setForeground(UiColors.SECONDARY);
        } else {
            kpiCharges.setText(formaterMontant(derniereSynthese.totalCharges()));
            kpiCharges.setForeground(COULEUR_DANGER);
        }
        if (derniereSynthese.solde() == null) {
            kpiSolde.setText("Réservé au médecin");
            kpiSolde.setForeground(UiColors.SECONDARY);
        } else {
            kpiSolde.setText(formaterMontant(derniereSynthese.solde()));
            kpiSolde.setForeground(derniereSynthese.solde().compareTo(BigDecimal.ZERO) >= 0
                    ? COULEUR_SUCCES : COULEUR_DANGER);
        }
        kpiImpayes.setText(derniereSynthese.nombreFacturesImpayees()
                + " (" + formaterMontant(derniereSynthese.montantImpayes()) + ")");
        graphiquePanel.setStatistique(derniereSynthese);
        modeleImpayes.setFactures(facturesImpayees);
    }

    private void exporterRapportCsv() {
        if (derniereSynthese == null) {
            return;
        }
        JFileChooser selecteur = new JFileChooser();
        selecteur.setDialogTitle("Exporter le rapport de caisse (CSV)");
        selecteur.setFileFilter(new FileNameExtensionFilter("Fichiers CSV (*.csv)", "csv"));
        selecteur.setSelectedFile(Path.of("rapport_caisse_" + LocalDate.now() + ".csv").toFile());
        if (selecteur.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destination = selecteur.getSelectedFile().toPath();
        if (!destination.getFileName().toString().toLowerCase().endsWith(".csv")) {
            destination = destination.resolveSibling(destination.getFileName() + ".csv");
        }

        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');
        csv.append("Indicateur;Valeur\n");
        csv.append("Date début;").append(FORMAT_DATE.format(derniereSynthese.dateDebut())).append('\n');
        csv.append("Date fin;").append(FORMAT_DATE.format(derniereSynthese.dateFin())).append('\n');
        csv.append("Recettes (DH);").append(valeurBrute(derniereSynthese.totalRecettes())).append('\n');
        csv.append("Charges (DH);").append(derniereSynthese.totalCharges() == null
                ? "Réservé au médecin" : valeurBrute(derniereSynthese.totalCharges())).append('\n');
        csv.append("Solde net (DH);").append(derniereSynthese.solde() == null
                ? "Réservé au médecin" : valeurBrute(derniereSynthese.solde())).append('\n');
        csv.append("Factures impayées (nombre);").append(derniereSynthese.nombreFacturesImpayees()).append('\n');
        csv.append("Montant impayés (DH);").append(valeurBrute(derniereSynthese.montantImpayes())).append('\n');
        csv.append("\nFactures impayées\n");
        csv.append("N° Facture;Date;Total (DH);Payé (DH);Reste (DH);Règlement\n");
        for (FactureDTO f : facturesImpayees) {
            csv.append(echapperCsv(f.numero())).append(';')
                    .append(f.dateFacture() == null ? "" : FORMAT_DATE.format(f.dateFacture().toLocalDate())).append(';')
                    .append(valeurBrute(f.total())).append(';')
                    .append(valeurBrute(f.totalPaye())).append(';')
                    .append(valeurBrute(f.reste())).append(';')
                    .append(echapperCsv(f.statutReglement())).append('\n');
        }

        try {
            Files.writeString(destination, csv.toString(), StandardCharsets.UTF_8);
            setEtat(EtatEcran.SUCCES, "Rapport exporté : " + destination.getFileName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Échec de l'export CSV : " + ex.getMessage(),
                    "Export", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void imprimerRapport() {
        if (derniereSynthese == null) {
            return;
        }
        StatistiqueDTO stats = derniereSynthese;
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Rapport de caisse DentalSoft");
        job.setPrintable(new Printable() {
            @Override
            public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
                if (pageIndex > 0) {
                    return NO_SUCH_PAGE;
                }
                Graphics2D g2 = (Graphics2D) graphics;
                g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
                int y = 26;
                g2.setFont(new Font("SansSerif", Font.BOLD, 16));
                g2.drawString("CABINET DENTAIRE YOU SMILE — RAPPORT DE CAISSE", 20, y);
                y += 22;
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.drawString("Période : du " + FORMAT_DATE.format(stats.dateDebut())
                        + " au " + FORMAT_DATE.format(stats.dateFin()), 20, y);
                y += 24;
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.drawString("Recettes (paiements) : " + formaterMontant(stats.totalRecettes()), 20, y);
                y += 18;
                g2.drawString("Charges : " + (stats.totalCharges() == null
                        ? "Réservé au médecin" : formaterMontant(stats.totalCharges())), 20, y);
                y += 18;
                g2.drawString("Solde net : " + (stats.solde() == null
                        ? "Réservé au médecin" : formaterMontant(stats.solde())), 20, y);
                y += 18;
                g2.drawString("Factures impayées : " + stats.nombreFacturesImpayees()
                        + " (" + formaterMontant(stats.montantImpayes()) + ")", 20, y);
                return PAGE_EXISTS;
            }
        });
        if (job.printDialog()) {
            try {
                job.print();
                setEtat(EtatEcran.SUCCES, "Rapport de caisse envoyé à l'impression.");
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this,
                        "Erreur lors de l'impression : " + ex.getMessage(),
                        "Impression", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void setEtat(EtatEcran etat, String texte) {
        chargementEnCours = etat == EtatEcran.CHARGEMENT;
        bandeauEtat.setText(texte == null || texte.isBlank() ? " " : texte);
        bandeauEtat.setForeground(switch (etat) {
            case ERREUR, SAISIE_INVALIDE -> COULEUR_DANGER;
            case SUCCES -> COULEUR_SUCCES;
            default -> UiColors.SECONDARY;
        });
        boutonActualiser.setEnabled(!chargementEnCours);
        boutonAppliquer.setEnabled(!chargementEnCours);
        boutonExporterCsv.setEnabled(!chargementEnCours && derniereSynthese != null);
        boutonImprimer.setEnabled(!chargementEnCours && derniereSynthese != null);
    }

    private <T> void executerAsync(TacheAsync<T> tache, Consumer<T> apresSucces, Runnable apresErreur) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return tache.executer();
            }

            @Override
            protected void done() {
                try {
                    apresSucces.accept(get());
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String message = cause.getMessage() != null
                            ? cause.getMessage() : "Erreur inattendue lors du chargement.";
                    setEtat(EtatEcran.ERREUR, message);
                    if (apresErreur != null) {
                        apresErreur.run();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private static LocalDate parserDate(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texte.trim(), FORMAT_DATE);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private static String formaterMontant(BigDecimal montant) {
        if (montant == null) {
            return "0,00 DH";
        }
        return DisplayFormats.formatAmount(montant.setScale(2, RoundingMode.HALF_UP));
    }

    private static String valeurBrute(BigDecimal montant) {
        return montant == null ? "0.00" : montant.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String echapperCsv(String valeur) {
        if (valeur == null) {
            return "";
        }
        return valeur.replace(";", ",").replace("\n", " ");
    }

    private record DonneesCaisse(StatistiqueDTO synthese, List<FactureDTO> factures) {}

    @FunctionalInterface
    private interface TacheAsync<T> {
        T executer() throws Exception;
    }

    private static final class GraphiqueCaissePanel extends JPanel {
        private StatistiqueDTO stat;

        GraphiqueCaissePanel() {
            setOpaque(false);
        }

        void setStatistique(StatistiqueDTO stat) {
            this.stat = stat;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (stat == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                List<Barre> barres = new ArrayList<>();
                barres.add(new Barre("Recettes", nonNull(stat.totalRecettes()), COULEUR_SUCCES));
                if (stat.totalCharges() != null) {
                    barres.add(new Barre("Charges", nonNull(stat.totalCharges()), COULEUR_DANGER));
                }
                if (stat.solde() != null) {
                    barres.add(new Barre("Solde net", nonNull(stat.solde()).abs(),
                            stat.solde().compareTo(BigDecimal.ZERO) >= 0 ? UiColors.PRIMARY : COULEUR_DANGER));
                }
                barres.add(new Barre("Impayés", nonNull(stat.montantImpayes()), UiColors.WARNING));

                BigDecimal max = BigDecimal.ONE;
                for (Barre b : barres) {
                    if (b.valeur().compareTo(max) > 0) {
                        max = b.valeur();
                    }
                }

                int labelWidth = 100;
                int valueWidth = 120;
                int trackWidth = Math.max(80, getWidth() - labelWidth - valueWidth - 24);
                int rowHeight = 28;
                int y = 10;

                g2.setFont(UiTypography.body());
                for (Barre b : barres) {
                    g2.setColor(UiColors.TEXT);
                    g2.drawString(b.libelle(), 4, y + 16);

                    g2.setColor(new Color(0xEEF2F6));
                    g2.fillRoundRect(labelWidth, y + 4, trackWidth, 16, 8, 8);

                    double ratio = b.valeur().doubleValue() / max.doubleValue();
                    int filled = (int) Math.round(trackWidth * Math.min(1.0, Math.max(0.0, ratio)));
                    if (filled > 0) {
                        g2.setColor(b.couleur());
                        g2.fillRoundRect(labelWidth, y + 4, Math.max(6, filled), 16, 8, 8);
                    }

                    g2.setColor(UiColors.SECONDARY);
                    String valTexte = b.libelle().equals("Solde net") && stat.solde() != null
                            ? formaterMontant(stat.solde())
                            : formaterMontant(b.valeur());
                    g2.drawString(valTexte, labelWidth + trackWidth + 12, y + 16);
                    y += rowHeight;
                }
            } finally {
                g2.dispose();
            }
        }

        private static BigDecimal nonNull(BigDecimal v) {
            return v == null ? BigDecimal.ZERO : v;
        }

        private record Barre(String libelle, BigDecimal valeur, Color couleur) {}
    }

    private static final class ImpayesTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {
                "N° Facture", "Date", "Total", "Payé", "Reste à payer", "Règlement"
        };
        private List<FactureDTO> factures = List.of();

        void setFactures(List<FactureDTO> factures) {
            this.factures = new ArrayList<>(factures);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return factures.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            FactureDTO f = factures.get(row);
            return switch (col) {
                case 0 -> f.numero();
                case 1 -> f.dateFacture() == null ? "—" : DisplayFormats.formatDate(f.dateFacture().toLocalDate());
                case 2 -> formaterMontant(f.total());
                case 3 -> formaterMontant(f.totalPaye());
                case 4 -> formaterMontant(f.reste());
                case 5 -> f.statutReglement();
                default -> "";
            };
        }
    }

    private static final class ReglementBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String texte = value == null ? "—" : value.toString();
            var badge = new StatusBadge(texte,
                    "PARTIELLEMENT_PAYEE".equals(texte) ? BadgeStyles.WARNING : BadgeStyles.DANGER);
            var conteneur = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 5));
            conteneur.setBackground(isSelected ? UiColors.SELECTION_BACKGROUND : UiColors.SURFACE);
            conteneur.add(badge);
            return conteneur;
        }
    }
}
