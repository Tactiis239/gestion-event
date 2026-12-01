package client;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Mise en forme des valeurs reçues du serveur avant de les afficher. */
public final class Format {
    /** Les types d'événement du protocole, et le texte affiché pour chacun (même ordre). */
    public static final String[] TYPES = {"ANNIVERSAIRE", "MARIAGE", "SOIREE", "AUTRE"};
    public static final String[] LIBELLES_TYPES = {"Anniversaire", "Mariage", "Soirée", "Autre"};

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH:mm", Locale.FRENCH);

    private Format() { }

    /** "2027-07-21T19:00" -> "21 juillet 2027 à 19:00" */
    public static String date(String dateIso) {
        return LocalDateTime.parse(dateIso).format(DATE);
    }

    /** "2.5" -> "2,50 €" */
    public static String prix(String nombre) {
        return String.format(Locale.FRENCH, "%.2f €", Double.parseDouble(nombre));
    }

    /** "SOIREE" -> "Soirée" */
    public static String type(String type) {
        for (int i = 0; i < TYPES.length; i++) {
            if (TYPES[i].equals(type)) {
                return LIBELLES_TYPES[i];
            }
        }
        return type;
    }
}
