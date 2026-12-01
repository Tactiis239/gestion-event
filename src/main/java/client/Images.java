package client;

import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;

import java.net.URL;

/**
 * Les photos du client, rangées dans src/main/resources/client/images :
 * connexion.jpg pour la page de connexion, puis une par type d'événement
 * (anniversaire.jpg, mariage.jpg, soiree.jpg, autre.jpg).
 * Le serveur ne transmet pas d'image : la photo d'un événement dépend seulement de son type.
 */
public final class Images {

    private Images() { }

    /**
     * Met la photo en fond de la zone, recadrée pour la remplir entièrement.
     * Renvoie false si le fichier n'existe pas : la zone garde alors sa couleur.
     */
    public static boolean mettreEnFond(Region zone, String nom) {
        URL url = Images.class.getResource("/client/images/" + nom + ".jpg");
        if (url == null) {
            zone.getStyleClass().add("sans-photo");     // fond gris défini dans style.css
            return false;
        }
        Image image = new Image(url.toExternalForm());
        double formeImage = image.getWidth() / image.getHeight();      // largeur / hauteur

        // À chaque fois que la zone change de taille, on recalcule le fond pour que la photo
        // la remplisse entièrement en restant centrée ; ce qui dépasse est coupé.
        // (Le mode "cover" de JavaFX existe, mais il cale la photo en haut à gauche au lieu de la centrer.)
        zone.layoutBoundsProperty().addListener((observable, avant, apres) -> {
            boolean zonePlusLarge = apres.getWidth() / apres.getHeight() > formeImage;
            BackgroundSize taille;
            if (zonePlusLarge) {
                // la photo prend toute la largeur ; sa hauteur suit et dépasse en haut et en bas
                taille = new BackgroundSize(1, BackgroundSize.AUTO, true, false, false, false);
            } else {
                // la photo prend toute la hauteur ; sa largeur suit et dépasse à gauche et à droite
                taille = new BackgroundSize(BackgroundSize.AUTO, 1, false, true, false, false);
            }
            zone.setBackground(new Background(new BackgroundImage(image,
                    BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER, taille)));
        });
        return true;
    }

    /**
     * Arrondit les coins de la zone avec un masque : sans cela, la photo de fond dépasse des coins.
     * Le masque suit la taille de la zone (bind), même quand la fenêtre est redimensionnée.
     */
    public static void arrondir(Region zone, double rayon) {
        Rectangle masque = new Rectangle();
        masque.setArcWidth(rayon * 2);
        masque.setArcHeight(rayon * 2);
        masque.widthProperty().bind(zone.widthProperty());
        masque.heightProperty().bind(zone.heightProperty());
        zone.setClip(masque);
    }

    /** "SOIREE" -> photo soiree.jpg */
    public static boolean mettreEnFondSelonType(Region zone, String typeEvenement) {
        return mettreEnFond(zone, typeEvenement.toLowerCase());
    }
}
