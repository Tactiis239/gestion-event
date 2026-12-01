package client;

import atlantafx.base.theme.Styles;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Page d'un événement : sa photo, ses informations, ses invités, ses organisateurs,
 * ses besoins avec le budget, et les messages à droite.
 * Les boutons de gestion n'apparaissent que pour un organisateur.
 * Après chaque action, la page est rechargée en entier depuis le serveur.
 */
public class VueEvenement extends HBox {
    private final AppClient app;
    private final String id;
    private final boolean organisateur;

    private final List<String[]> invites;           // idPersonne;prenom;nom;statut
    private final List<String[]> organisateurs;     // idPersonne;prenom;nom

    public VueEvenement(AppClient app, String id) {
        this.app = app;
        this.id = id;

        // Tout ce qu'il faut afficher est demandé au serveur
        ConnexionServeur serveur = app.getServeur();
        String[] detail = serveur.envoyer("DETAIL_EVENEMENT", id).get(0);   // id;nom;type;date;lieu;prix;description;role
        organisateur = detail[7].equals("ORGANISATEUR");
        invites = serveur.envoyer("LISTER_INVITES", id);
        organisateurs = serveur.envoyer("LISTER_ORGANISATEURS", id);
        List<String[]> besoins = serveur.envoyer("LISTER_BESOINS", id);
        String budget = serveur.envoyer("BUDGET", id).get(0)[0];
        List<String[]> messages = serveur.envoyer("LISTER_MESSAGES", id);

        // Partie gauche : une pile de cartes
        VBox invitesCarte = creerInvites();
        VBox organisateursCarte = creerOrganisateurs();
        HBox.setHgrow(invitesCarte, Priority.ALWAYS);
        HBox.setHgrow(organisateursCarte, Priority.ALWAYS);
        HBox personnes = new HBox(20, invitesCarte, organisateursCarte);

        VBox gauche = new VBox(20, creerInformations(detail), personnes, creerBesoins(besoins, budget));
        gauche.getStyleClass().add("page");

        // Bannière : la photo du type d'événement, en bandeau au-dessus des cartes
        Region banniere = new Region();
        banniere.setMinHeight(190);
        if (Images.mettreEnFondSelonType(banniere, detail[2])) {
            Images.arrondir(banniere, 14);
            gauche.getChildren().add(0, banniere);
        }

        ScrollPane defilement = new ScrollPane(gauche);
        defilement.setFitToWidth(true);
        HBox.setHgrow(defilement, Priority.ALWAYS);

        getChildren().addAll(defilement, creerMessages(messages));
    }

    // ------------------------------------------------------------ informations

    private VBox creerInformations(String[] detail) {
        Label nom = new Label(detail[1]);
        nom.getStyleClass().add(Styles.TITLE_1);
        nom.setWrapText(true);

        HBox titre = new HBox(12, nom, pastille(Format.type(detail[2]), "pastille"));
        titre.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label(detail[6]);
        description.setWrapText(true);

        HBox infos = new HBox(40,
                info("Date", Format.date(detail[3])),
                info("Prix", Format.prix(detail[5])),
                info("Adresse", detail[4].isEmpty() ? "—" : detail[4]));

        VBox carte = new VBox(14, titre, description, infos);
        carte.getStyleClass().add("carte");
        if (organisateur) {
            Button modifier = new Button("Modifier l'événement");
            modifier.setOnAction(e -> app.afficherFormulaire(detail));
            carte.getChildren().add(modifier);
        }
        return carte;
    }

    /** Un petit intitulé gris au-dessus de sa valeur. */
    private VBox info(String intitule, String valeur) {
        Label valeurLabel = new Label(valeur);
        valeurLabel.getStyleClass().add(Styles.TEXT_BOLD);
        return new VBox(2, discret(intitule), valeurLabel);
    }

    // ------------------------------------------------------------ invités et organisateurs

    private VBox creerInvites() {
        VBox carte = new VBox(10, enTete("Invités", "Ajouter un invité", "INVITER"));
        for (String[] invite : invites) {
            HBox ligne = new HBox(10, new Label(invite[1] + " " + invite[2]), pastilleStatut(invite[3]));
            ligne.setAlignment(Pos.CENTER_LEFT);
            carte.getChildren().add(ligne);
        }
        if (invites.isEmpty()) {
            carte.getChildren().add(discret("Aucun invité"));
        }
        carte.getStyleClass().add("carte");
        return carte;
    }

    private VBox creerOrganisateurs() {
        VBox carte = new VBox(10, enTete("Organisateurs", "Ajouter un co-organisateur", "AJOUTER_ORGANISATEUR"));
        for (String[] personne : organisateurs) {
            carte.getChildren().add(new Label(personne[1] + " " + personne[2]));
        }
        carte.getStyleClass().add("carte");
        return carte;
    }

    /**
     * Titre d'une carte, avec pour un organisateur le bouton "+ Ajouter" qui demande une adresse e-mail
     * et envoie la commande donnée (INVITER ou AJOUTER_ORGANISATEUR).
     */
    private HBox enTete(String titre, String titreDialogue, String commande) {
        Button ajouter = new Button("+ Ajouter");
        ajouter.setOnAction(e -> {
            TextInputDialog dialogue = new TextInputDialog();
            dialogue.setTitle(titreDialogue);
            dialogue.setHeaderText(titreDialogue);
            dialogue.setContentText("Adresse e-mail :");
            Optional<String> email = dialogue.showAndWait();    // vide si l'utilisateur annule
            if (email.isPresent()) {
                executer(commande, id, email.get().trim());
            }
        });
        return enTete(titre, ajouter);
    }

    /** Titre d'une carte à gauche, bouton d'ajout à droite (seulement pour un organisateur). */
    private HBox enTete(String titre, Button ajouter) {
        Label label = new Label(titre);
        label.getStyleClass().add(Styles.TITLE_4);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        HBox enTete = new HBox(10, label, espace);
        enTete.setAlignment(Pos.CENTER_LEFT);
        if (organisateur) {
            ajouter.getStyleClass().addAll(Styles.FLAT, Styles.ACCENT, Styles.SMALL);
            enTete.getChildren().add(ajouter);
        }
        return enTete;
    }

    /** Pastille de couleur selon la réponse de l'invité. */
    private Label pastilleStatut(String statut) {
        switch (statut) {
            case "ACCEPTEE": return pastille("a accepté", "pastille-succes");
            case "REFUSEE":  return pastille("a refusé", "pastille-refus");
            default:         return pastille("en attente", "pastille-attente");
        }
    }

    // ------------------------------------------------------------ besoins et budget

    private VBox creerBesoins(List<String[]> besoins, String budget) {
        Button ajouter = new Button("+ Ajouter");
        ajouter.setOnAction(e -> {
            DialogueBesoin dialogue = new DialogueBesoin();
            Optional<ButtonType> choix = dialogue.showAndWait();
            if (choix.isPresent() && choix.get() == ButtonType.OK) {
                executer("AJOUTER_BESOIN", dialogue.champs(id));
            }
        });

        VBox carte = new VBox(0, enTete("Besoins", ajouter));
        for (String[] besoin : besoins) {
            carte.getChildren().add(creerBesoin(besoin));
        }
        if (besoins.isEmpty()) {
            Label aucun = discret("Aucun besoin");
            aucun.getStyleClass().add("ligne-besoin");
            aucun.setMaxWidth(Double.MAX_VALUE);
            carte.getChildren().add(aucun);
        }

        // Dernière ligne : le budget total, aligné à droite
        Label intitule = new Label("Budget total");
        intitule.getStyleClass().add(Styles.TEXT_BOLD);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label total = new Label(Format.prix(budget));
        total.getStyleClass().add(Styles.TITLE_4);
        HBox ligneBudget = new HBox(intitule, espace, total);
        ligneBudget.setAlignment(Pos.CENTER_LEFT);
        ligneBudget.getStyleClass().add("ligne-besoin");

        carte.getChildren().add(ligneBudget);
        carte.getStyleClass().add("carte");
        return carte;
    }

    /** besoin = idBesoin;type;nom;prix;quantite;cout;idAcheteur;nomAcheteur;...champs du type */
    private VBox creerBesoin(String[] besoin) {
        String idBesoin = besoin[0];

        // Première ligne : quantité, nom, caractéristiques ... coût
        Label nom = new Label(besoin[2]);
        nom.getStyleClass().add(Styles.TEXT_BOLD);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label cout = new Label(Format.prix(besoin[5]));
        HBox ligne = new HBox(10, pastille("× " + besoin[4], "pastille"), nom,
                discret(caracteristiques(besoin)), espace, cout);
        ligne.setAlignment(Pos.CENTER_LEFT);

        // Seconde ligne : qui s'en occupe ... actions
        Label acheteur = besoin[7].isEmpty()
                ? pastille("personne ne s'en occupe", "pastille-attente")
                : pastille("pris en charge par " + besoin[7], "pastille-succes");
        Region espaceActions = new Region();
        HBox.setHgrow(espaceActions, Priority.ALWAYS);

        // Tout participant peut prendre un besoin ; attribuer et supprimer sont réservés aux organisateurs
        Button prendre = new Button("Je m'en occupe");
        prendre.getStyleClass().addAll(Styles.FLAT, Styles.ACCENT, Styles.SMALL);
        prendre.setOnAction(e -> executer("PRENDRE_BESOIN", id, idBesoin));
        HBox actions = new HBox(4, acheteur, espaceActions, prendre);
        actions.setAlignment(Pos.CENTER_LEFT);

        if (organisateur) {
            Button attribuer = new Button("Attribuer");
            attribuer.getStyleClass().addAll(Styles.FLAT, Styles.SMALL);
            attribuer.setOnAction(e -> attribuer(idBesoin));

            Button supprimer = new Button("Supprimer");
            supprimer.getStyleClass().addAll(Styles.FLAT, Styles.DANGER, Styles.SMALL);
            supprimer.setOnAction(e -> executer("SUPPRIMER_BESOIN", id, idBesoin));

            actions.getChildren().addAll(attribuer, supprimer);
        }

        VBox boite = new VBox(6, ligne, actions);
        boite.getStyleClass().add("ligne-besoin");
        return boite;
    }

    /** Les champs propres au type du besoin, à partir du champ 8. */
    private String caracteristiques(String[] besoin) {
        switch (besoin[1]) {
            case "CONSOMMABLE":         // perissable
                return besoin[8].equals("true") ? "périssable" : "";
            case "MATERIEL_SON":        // aRendre;etat;decibels;puissanceWatts
                return besoin[10] + " dB, " + besoin[11] + " W" + (besoin[8].equals("true") ? ", à rendre" : "");
            default:                    // MATERIEL_LUMIERE : aRendre;etat;lumens;couleur
                return besoin[10] + " lm, " + besoin[11] + (besoin[8].equals("true") ? ", à rendre" : "");
        }
    }

    /** Demande à l'organisateur de choisir un participant, puis lui attribue le besoin. */
    private void attribuer(String idBesoin) {
        // Participants = organisateurs + invités qui ont accepté. Deux listes de même ordre : les noms et les ids.
        List<String> noms = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (String[] personne : organisateurs) {
            ids.add(personne[0]);
            noms.add(personne[1] + " " + personne[2]);
        }
        for (String[] invite : invites) {
            if (invite[3].equals("ACCEPTEE") && !ids.contains(invite[0])) {
                ids.add(invite[0]);
                noms.add(invite[1] + " " + invite[2]);
            }
        }

        ChoiceDialog<String> dialogue = new ChoiceDialog<>(noms.get(0), noms);
        dialogue.setTitle("Attribuer le besoin");
        dialogue.setHeaderText("Attribuer le besoin");
        dialogue.setContentText("Participant :");
        Optional<String> choix = dialogue.showAndWait();
        if (choix.isPresent()) {
            String idPersonne = ids.get(noms.indexOf(choix.get()));
            executer("ATTRIBUER_BESOIN", id, idBesoin, idPersonne);
        }
    }

    // ------------------------------------------------------------ messages

    private VBox creerMessages(List<String[]> messages) {
        Label titre = new Label("Messages");
        titre.getStyleClass().add(Styles.TITLE_4);

        // Chaque élément : idMessage;date;nomEnvoyeur;contenu
        VBox liste = new VBox(10);
        for (String[] message : messages) {
            Label envoyeur = new Label(message[2]);
            envoyeur.getStyleClass().add(Styles.TEXT_BOLD);
            Label contenu = new Label(message[3]);
            contenu.setWrapText(true);
            VBox bulle = new VBox(2, envoyeur, contenu, discret(Format.date(message[1])));
            bulle.getStyleClass().add("bulle");
            liste.getChildren().add(bulle);
        }
        if (messages.isEmpty()) {
            liste.getChildren().add(discret("Aucun message"));
        }

        ScrollPane defilement = new ScrollPane(liste);
        defilement.setFitToWidth(true);
        VBox.setVgrow(defilement, Priority.ALWAYS);
        Platform.runLater(() -> defilement.setVvalue(1));       // une fois affiché : descendre au dernier message

        TextField saisie = new TextField();
        saisie.setPromptText("Votre message");
        HBox.setHgrow(saisie, Priority.ALWAYS);
        Button envoyer = new Button("Envoyer");
        envoyer.getStyleClass().add(Styles.ACCENT);
        envoyer.setMinWidth(Region.USE_PREF_SIZE);              // ne pas couper le texte du bouton
        envoyer.setOnAction(e -> executer("ENVOYER_MESSAGE", id, saisie.getText()));
        saisie.setOnAction(e -> envoyer.fire());                // la touche Entrée envoie aussi

        VBox panneau = new VBox(16, titre, defilement, new HBox(8, saisie, envoyer));
        panneau.getStyleClass().add("panneau-messages");
        panneau.setPrefWidth(340);
        panneau.setMinWidth(340);
        return panneau;
    }

    // ------------------------------------------------------------ utilitaires

    /** Envoie une commande au serveur puis recharge la page ; en cas de refus, affiche le message d'erreur. */
    private void executer(String commande, String... champs) {
        try {
            app.getServeur().envoyer(commande, champs);
            app.afficherEvenement(id);
        } catch (ErreurServeurException e) {
            app.afficherErreur(e.getMessage());
        }
    }

    /** Texte gris et petit. */
    private Label discret(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().addAll(Styles.TEXT_MUTED, Styles.TEXT_SMALL);
        return label;
    }

    /** Petit texte sur fond coloré arrondi ; la classe CSS choisit la couleur. */
    private Label pastille(String texte, String classeCss) {
        Label label = new Label(texte);
        label.getStyleClass().add(classeCss);
        label.setMinWidth(Region.USE_PREF_SIZE);
        return label;
    }
}
