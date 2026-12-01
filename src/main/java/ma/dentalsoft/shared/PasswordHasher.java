package ma.dentalsoft.shared;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordHasher {

    private static final int COUT = 12;
    private static final String FORMAT_BCRYPT =
            "\\A\\$2[aby]\\$(0[4-9]|1[0-6])\\$[./A-Za-z0-9]{53}\\z";

    private PasswordHasher() {}

    public static String hash(String motDePasse) {
        if (motDePasse == null || motDePasse.isEmpty()) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire.");
        }
        return BCrypt.hashpw(motDePasse, BCrypt.gensalt(COUT));
    }

    public static boolean verify(String motDePasse, String stocke) {
        if (motDePasse == null || motDePasse.isEmpty()
                || stocke == null || !stocke.matches(FORMAT_BCRYPT)) {
            return false;
        }
        try {
            return BCrypt.checkpw(motDePasse, stocke);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
