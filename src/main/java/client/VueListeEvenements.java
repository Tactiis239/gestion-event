package client;

import atlantafx.base.theme.Styles;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Page d'accueil : une carte par événement que j'organise ou dont j'ai accepté l'invitation. */
public class VueListeEvenements extends ScrollPane {

    public VueListeEvenements(AppClient app) {
        Label titre = new Label("Mes événements");
        titre.getStyleClass().add(Styles.TITLE_2);

        // FlowPane : les cartes se rangent en ligne et passent à la ligne quand la fenêtre est trop étroite
        FlowPane cartes = new FlowPane(20, 20);

        // Chaque élément : idEvenement;nom;type;date;lieu;role
        for (String[] evenement : app.getServeur().envoyer("LISTER_EVENEMENTS")) {
            String id = evenement[0];
            String role = evenement[5];

            // Les invitations en attente sont dans les notifications ; les refusées ne sont pas affichées
            if (role.equals("ORGANISATEUR") || role.equals("ACCEPTEE")) {
                Label pastille = new Label(role.equals("ORGANISATEUR") ? "Organisateur" : "Invité");
                pastille.getStyleClass().add("pastille-photo");
                Label nom = new Label(evenement[1]);
                nom.getStyleClass().add("carte-nom");
                nom.setWrapText(true);
                Label date = new Label(Format.type(evenement[2]) + " · " + Format.date(evenement[3]));

                VBox textes = new VBox(6, pastille, nom, date);
                textes.getStyleClass().add("carte-textes");

                // StackPane : les enfants sont empilés. La photo est le fond de la carte,
                // un voile sombre passe par-dessus pour que le texte blanc reste lisible.
                StackPane carte = new StackPane();
                if (Images.mettreEnFondSelonType(carte, evenement[2])) {
                    Region voile = new Region();
                    voile.getStyleClass().add("voile");
                    carte.getChildren().add(voile);
                }
                carte.getChildren().add(textes);
                carte.getStyleClass().add("carte-evenement");
                Images.arrondir(carte, 14);
                carte.setOnMouseClicked(e -> app.afficherEvenement(id));
                cartes.getChildren().add(carte);
            }
        }

        VBox page = new VBox(22, titre, cartes);
        if (cartes.getChildren().isEmpty()) {
            Label vide = new Label("Aucun événement pour l'instant. Créez-en un avec le bouton en haut.");
            vide.getStyleClass().add(Styles.TEXT_MUTED);
            page.getChildren().add(vide);
        }
        page.getStyleClass().add("page");

        // La page défile si les cartes ne tiennent pas dans la fenêtre
        setContent(page);
        setFitToWidth(true);
    }
}
