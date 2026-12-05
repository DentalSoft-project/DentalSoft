package ma.dentalsoft.shared.formatting;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

public final class DisplayFormats {
    private static final Locale LOCALE = Locale.forLanguageTag("fr-MA");
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/uuuu", LOCALE);

    private DisplayFormats() {
    }

    public static String formatDate(LocalDate date) {
        return DATE_FORMATTER.format(Objects.requireNonNull(date, "date"));
    }

    public static String formatAmount(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(LOCALE);
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator(' ');
        DecimalFormat formatter = new DecimalFormat("#,##0.00", symbols);
        formatter.setRoundingMode(RoundingMode.UNNECESSARY);
        return formatter.format(Objects.requireNonNull(amount, "amount")) + " DH";
    }
}
