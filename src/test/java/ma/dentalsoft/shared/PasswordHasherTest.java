package ma.dentalsoft.shared;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void hashesPasswordInsteadOfReturningPlainText() {
        var motDePasse = "DentalSoft-test-2026!";

        var hash = PasswordHasher.hash(motDePasse);

        assertNotEquals(motDePasse, hash);
        assertTrue(hash.startsWith("$2a$"));
    }

    @Test
    void generatesDifferentHashesForSamePassword() {
        var motDePasse = "DentalSoft-test-2026!";

        assertNotEquals(PasswordHasher.hash(motDePasse), PasswordHasher.hash(motDePasse));
    }

    @Test
    void verifiesCorrectAndIncorrectPasswords() {
        var hash = PasswordHasher.hash("DentalSoft-test-2026!");

        assertTrue(PasswordHasher.verify("DentalSoft-test-2026!", hash));
        assertFalse(PasswordHasher.verify("mauvais-mot-de-passe", hash));
    }

    @Test
    void rejectsInvalidHashesAndEmptyOrNullPasswordsWithoutThrowing() {
        assertFalse(PasswordHasher.verify("mot-de-passe", "pas-un-hash-bcrypt"));
        assertFalse(PasswordHasher.verify("mot-de-passe", "$2a$12$" + "a".repeat(53)));
        assertFalse(PasswordHasher.verify("mot-de-passe", ""));
        assertFalse(PasswordHasher.verify("mot-de-passe", null));
        assertFalse(PasswordHasher.verify(null, PasswordHasher.hash("mot-de-passe")));
        assertFalse(PasswordHasher.verify("", PasswordHasher.hash("mot-de-passe")));
    }
}
