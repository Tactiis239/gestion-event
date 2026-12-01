package commun;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * L'adresse et le port du serveur, lus une seule fois dans reseau.properties.
 * Le serveur et les clients passent tous par cette classe : pour changer de port ou de machine,
 * il n'y a qu'un fichier à modifier.
 */
public final class ConfigReseau {
    private static final Properties PROPRIETES = charger();

    private ConfigReseau() { }

    private static Properties charger() {
        Properties p = new Properties();
        try (InputStream in = ConfigReseau.class.getResourceAsStream("/reseau.properties")) {
            if (in == null) {
                throw new IllegalStateException("reseau.properties introuvable dans src/main/resources");
            }
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de reseau.properties impossible", e);
        }
        return p;
    }

    /** L'adresse du serveur vue par les clients : localhost, ou une adresse IP. */
    public static String adresse() {
        return PROPRIETES.getProperty("serveur.adresse").trim();
    }

    /** Le port sur lequel le serveur écoute et auquel les clients se connectent. */
    public static int port() {
        return Integer.parseInt(PROPRIETES.getProperty("serveur.port").trim());
    }
}
