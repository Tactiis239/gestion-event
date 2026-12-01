package client;

import javafx.application.Application;

/**
 * Point d'entrée du client JavaFX : c'est cette classe qu'on lance (clic droit > Run).
 * Lancer directement AppClient depuis l'IDE échoue avec "JavaFX runtime components are missing" :
 * passer par une classe qui n'hérite pas d'Application évite ce problème.
 *
 * L'adresse et le port du serveur viennent de reseau.properties.
 * Argument facultatif : une autre adresse de serveur, par exemple 192.168.1.42.
 */
public class LanceurClient {

    public static void main(String[] args) {
        Application.launch(AppClient.class, args);
    }
}
