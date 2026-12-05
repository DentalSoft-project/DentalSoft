package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.ui.controllers.AgendaController;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AgendaPanel extends JPanel {

    private final AgendaController controller;
    private final Long medecinId;
    private JTextField txtDate;
    private JButton btnCharger;
    private JButton btnBloquer;
    private JList<String> listCreneaux;
    private DefaultListModel<String> listModel;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public AgendaPanel(AgendaController controller, Long medecinId) {
        this.controller = controller;
        this.medecinId = medecinId;
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel panelHaut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelHaut.add(new JLabel("Date (jj/mm/aaaa) : "));
        txtDate = new JTextField(10);
        txtDate.setText(LocalDate.now().format(DATE_FORMAT));
        btnCharger = new JButton("Charger");
        btnBloquer = new JButton("Bloquer ce jour");
        panelHaut.add(txtDate);
        panelHaut.add(btnCharger);
        panelHaut.add(btnBloquer);

        listModel = new DefaultListModel<>();
        listCreneaux = new JList<>(listModel);
        JScrollPane scrollPane = new JScrollPane(listCreneaux);

        add(panelHaut, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        btnCharger.addActionListener(e -> chargerCreneaux());
        btnBloquer.addActionListener(e -> {
            try {
                LocalDate date = LocalDate.parse(txtDate.getText().trim(), DATE_FORMAT);
                controller.ajouterJourIndisponible(medecinId, date, "Congé");
                chargerCreneaux();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Date invalide.", "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void chargerCreneaux() {
        try {
            LocalDate date = LocalDate.parse(txtDate.getText().trim(), DATE_FORMAT);
            List<CreneauDisponibleDTO> creneaux = controller.chargerCreneauxDisponibles(medecinId, date);
            listModel.clear();
            if (creneaux.isEmpty()) {
                listModel.addElement("Aucun créneau disponible (jour bloqué ou complet).");
            } else {
                for (CreneauDisponibleDTO c : creneaux) {
                    listModel.addElement(c.getDebut().toLocalTime() + " - " + c.getFin().toLocalTime());
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Date invalide.", "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}