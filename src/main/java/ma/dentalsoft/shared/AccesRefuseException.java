package ma.dentalsoft.shared;

/** Refus d'accès à une opération protégée lorsque la session ou le droit est absent. */
public class AccesRefuseException extends RuntimeException {
    public AccesRefuseException(String message) {
        super(message);
    }
}
