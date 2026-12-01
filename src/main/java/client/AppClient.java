package client;

import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Styles;
import commun.ConfigReseau;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

/**
 * La fenêtre du client. Elle garde la connexion au serveur et change de page :
 * chaque page est une classe Vue... placée au centre, sous la barre de navigation.
 *
 * Apparence : le thème AtlantaFX donne le style des contrôles (boutons, champs, dialogues) ;
 * les classes de Styles (ACCENT, FLAT, TEXT_MUTED...) choisissent une variante ;
 * style.css ajoute ce qui est propre à l'application (cartes, barre, pastilles).
 */
public class AppClient extends Application {
    private Stage fenetre;
    private ConnexionServeur serveur;
    private String nomConnecte;

    @Override
    public void start(Stage stage) {
        fenetre = stage;

        // Le thème de toute l'application. Pour un thème sombre : remplacer PrimerLight par PrimerDark.
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());

        // Adresse du serveur : celle de reseau.properties, sauf si on en donne une en argument du programme
        String adresse = ConfigReseau.adresse();
        List<String> arguments = getParameters().getRaw();
        if (!arguments.isEmpty()) {
            adresse = arguments.get(0);
        }

        try {
            serveur = new ConnexionServeur(adresse);
        } catch (IOException e) {
            afficherErreur("Serveur injoignable (" + adresse + "). Lancez d'abord serveur.Serveur.");
            Platform.exit();
            return;
        }

        Scene scene = new Scene(new VueConnexion(this), 1150, 760);
        scene.getStylesheets().add(getClass().getResource("/client/style.css").toExternalForm());
        stage.setTitle("GestionEvent");
        stage.setScene(scene);
        stage.show();
    }

    /** Appelée par JavaFX à la fermeture de la fenêtre : fermer la socket déconnecte le client. */
    @Override
    public void stop() {
        if (serveur != null) {
            serveur.fermer();
        }
    }

    // ------------------------------------------------------------ navigation

    public void afficherListe() {
        try {
            afficherPage(new VueListeEvenements(this));
        } catch (ErreurServeurException e) {
            afficherErreur(e.getMessage());
        }
    }

    public void afficherNotifications() {
        try {
            afficherPage(new VueNotifications(this));
        } catch (ErreurServeurException e) {
            afficherErreur(e.getMessage());
        }
    }

    public void afficherEvenement(String idEvenement) {
        try {
            afficherPage(new VueEvenement(this, idEvenement));
        } catch (ErreurServeurException e) {
            afficherErreur(e.getMessage());
        }
    }

    /** Formulaire de création ; ou de modification si on lui donne les champs d'un événement existant. */
    public void afficherFormulaire(String[] evenement) {
        try {
            afficherPage(new VueFormulaireEvenement(this, evenement));
        } catch (ErreurServeurException e) {
            afficherErreur(e.getMessage());
        }
    }

    /** Remplace le contenu de la fenêtre : la barre de navigation en haut, la page au centre. */
    private void afficherPage(Node page) {
        BorderPane racine = new BorderPane();
        racine.setTop(creerBarre());
        racine.setCenter(page);
        racine.getStyleClass().add("fond-page");
        fenetre.getScene().setRoot(racine);
    }

    private HBox creerBarre() {
        Label logo = new Label("GestionEvent");
        logo.getStyleClass().add("logo");

        Button mesEvenements = new Button("Mes événements");
        mesEvenements.getStyleClass().add(Styles.FLAT);
        mesEvenements.setOnAction(e -> afficherListe());

        Button creer = new Button("+ Créer un événement");
        creer.getStyleClass().add(Styles.FLAT);
        creer.setOnAction(e -> afficherFormulaire(null));

        // Le bouton passe en couleur quand il y a des invitations à traiter
        int invitations = compterInvitations();
        Button notifications = new Button("Notifications");
        notifications.getStyleClass().add(Styles.FLAT);
        if (invitations > 0) {
            notifications.setText("Notifications (" + invitations + ")");
            notifications.getStyleClass().add(Styles.ACCENT);
        }
        notifications.setOnAction(e -> afficherNotifications());

        // Une région vide qui s'étire pour pousser le nom à droite
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        Label nom = new Label(nomConnecte);
        nom.getStyleClass().add(Styles.TEXT_MUTED);

        HBox barre = new HBox(12, logo, mesEvenements, creer, notifications, espace, nom);
        barre.setAlignment(Pos.CENTER_LEFT);
        barre.getStyleClass().add("barre");
        return barre;
    }

    /** Le serveur n'envoie rien de lui-même : on recompte les invitations en attente à chaque changement de page. */
    private int compterInvitations() {
        int nombre = 0;
        for (String[] evenement : serveur.envoyer("LISTER_EVENEMENTS")) {
            if (evenement[5].equals("EN_ATTENTE")) {        // champ 5 : le rôle
                nombre++;
            }
        }
        return nombre;
    }

    // ------------------------------------------------------------ utilitaires

    public void afficherErreur(String message) {
        Alert alerte = new Alert(Alert.AlertType.ERROR);
        alerte.setTitle("GestionEvent");
        alerte.setHeaderText(null);
        alerte.setContentText(message);
        alerte.showAndWait();
    }

    public ConnexionServeur getServeur() {
        return serveur;
    }

    public void setNomConnecte(String nomConnecte) {
        this.nomConnecte = nomConnecte;
    }
}
