package ma.dentalsoft.ui.util;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.api.CabinetService;
import ma.dentalsoft.session.SessionManager;

import java.util.List;
import java.util.Objects;

/**
 * Résout dynamiquement les informations du cabinet médical de l'utilisateur connecté
 * (multi-cabinets : chaque nouveau cabinet créé par l'administrateur apparaît
 * automatiquement sur les ordonnances, certificats, factures, reçus, caisse et À propos).
 */
public final class CabinetCourantHelper {

    private CabinetCourantHelper() {}

    public static CabinetMedical obtenirCabinetCourant() {
        try {
            CabinetService service = ApplicationContext.getInstance().getBean(CabinetService.class);
            if (service == null) return null;
            List<CabinetMedical> cabinets = service.listerCabinets();
            if (cabinets == null || cabinets.isEmpty()) return null;

            Utilisateur u = SessionManager.getInstance().getUtilisateur();
            Long cabinetId = u != null ? u.getCabinetId() : null;
            if (cabinetId != null) {
                for (CabinetMedical c : cabinets) {
                    if (Objects.equals(c.getId(), cabinetId)) {
                        return c;
                    }
                }
            }
            return cabinets.get(0);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static String nomCabinet() {
        CabinetMedical c = obtenirCabinetCourant();
        if (c != null && c.getNom() != null && !c.getNom().isBlank()) {
            return c.getNom().trim();
        }
        return "Cabinet Dentaire DentalSoft";
    }

    public static String sousTitreCabinet() {
        CabinetMedical c = obtenirCabinetCourant();
        if (c == null) {
            return "Cabinet Dentaire DentalSoft";
        }
        StringBuilder sb = new StringBuilder();
        if (c.getNom() != null && !c.getNom().isBlank()) {
            sb.append(c.getNom().trim());
        }
        if (c.getAdresse() != null && !c.getAdresse().isBlank()) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(c.getAdresse().trim());
        }
        if (c.getTelephone1() != null && !c.getTelephone1().isBlank()) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(c.getTelephone1().trim());
        }
        return sb.length() > 0 ? sb.toString() : "Cabinet Dentaire DentalSoft";
    }
}
