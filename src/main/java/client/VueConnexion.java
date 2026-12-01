package client;

import atlantafx.base.theme.Styles;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Page de connexion : e-mail et mot de passe dans une carte blanche, sur une photo de fête. */
public class VueConnexion extends StackPane {

    public VueConnexion(AppClient app) {
        Label logo = new Label("GestionEvent");
        logo.getStyleClass().add("logo");
        Label accroche = new Label("Organisez vos événements entre amis.");
        accroche.getStyleClass().add(Styles.TEXT_MUTED);

        TextField email = new TextField();
        email.setPromptText("prenom@example.org");
        PasswordField motDePasse = new PasswordField();

        Label erreur = new Label();
        erreur.getStyleClass().add("erreur");

        Button connecter = new Button("Se connecter");
        connecter.getStyleClass().addAll(Styles.ACCENT, Styles.LARGE);
        connecter.setMaxWidth(Double.MAX_VALUE);
        connecter.setDefaultButton(true);           // la touche Entrée déclenche ce bouton

        connecter.setOnAction(e -> {
            try {
                // Réponse : OK|idPersonne;prenom;nom
                String[] personne = app.getServeur().envoyer("CONNEXION", email.getText(), motDePasse.getText()).get(0);
                app.setNomConnecte(personne[1] + " " + personne[2]);
                app.afficherListe();
            } catch (ErreurServeurException ex) {
                erreur.setText(ex.getMessage());
            }
        });

        VBox carte = new VBox(10, logo, accroche, new Label("Adresse e-mail"), email,
                new Label("Mot de passe"), motDePasse, erreur, connecter);
        carte.getStyleClass().add("carte-connexion");
        carte.setMaxSize(420, Region.USE_PREF_SIZE);    // la carte ne s'étire pas dans toute la fenêtre

        Images.mettreEnFond(this, "connexion");
        getChildren().add(carte);
    }
}
