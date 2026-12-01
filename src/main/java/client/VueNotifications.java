package client;

import atlantafx.base.theme.Styles;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Les invitations en attente de réponse, avec les boutons Accepter et Refuser. */
public class VueNotifications extends VBox {
    private final AppClient app;

    public VueNotifications(AppClient app) {
        this.app = app;

        Label titre = new Label("Notifications");
        titre.getStyleClass().add(Styles.TITLE_2);
        getChildren().add(titre);

        // Chaque élément : idEvenement;nom;type;date;lieu;role
        for (String[] evenement : app.getServeur().envoyer("LISTER_EVENEMENTS")) {
            if (evenement[5].equals("EN_ATTENTE")) {
                String id = evenement[0];

                Label nom = new Label(evenement[1]);
                nom.getStyleClass().add(Styles.TITLE_4);
                Label texte = new Label("Vous êtes invité à cet événement, prévu le " + Format.date(evenement[3]) + ".");
                texte.setWrapText(true);

                Button accepter = new Button("Accepter");
                accepter.getStyleClass().add(Styles.ACCENT);
                accepter.setOnAction(e -> repondre(id, "ACCEPTER"));

                Button refuser = new Button("Refuser");
                refuser.setOnAction(e -> repondre(id, "REFUSER"));

                VBox invitation = new VBox(10, nom, texte, new HBox(10, accepter, refuser));
                invitation.getStyleClass().add("carte");
                invitation.setMaxWidth(560);
                getChildren().add(invitation);
            }
        }

        if (getChildren().size() == 1) {            // il n'y a que le titre
            Label vide = new Label("Aucune invitation en attente.");
            vide.getStyleClass().add(Styles.TEXT_MUTED);
            getChildren().add(vide);
        }
        setSpacing(20);
        getStyleClass().add("page");
    }

    private void repondre(String idEvenement, String reponse) {
        try {
            app.getServeur().envoyer("REPONDRE_INVITATION", idEvenement, reponse);
            app.afficherNotifications();            // recharger la page : l'invitation a disparu
        } catch (ErreurServeurException e) {
            app.afficherErreur(e.getMessage());
        }
    }
}
