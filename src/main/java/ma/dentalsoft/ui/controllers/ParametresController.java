package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcParametresRepository.ParametresCabinetDTO;
import ma.dentalsoft.service.impl.ParametresServiceImpl;

import java.sql.SQLException;
import java.util.Objects;

/** Contrôleur Swing pour l'écran Paramètres du cabinet & système. */
public class ParametresController {

    private final ParametresServiceImpl service;

    public ParametresController() {
        this(new ParametresServiceImpl());
    }

    public ParametresController(ParametresServiceImpl service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    public ParametresCabinetDTO charger() throws SQLException {
        return service.charger();
    }

    public void enregistrer(ParametresCabinetDTO dto) throws SQLException {
        service.enregistrer(dto);
    }
}
