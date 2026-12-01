package client;

import atlantafx.base.theme.Styles;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Formulaire d'un événement. Sert à la création (evenement == null)
 * et à la modification (evenement = les champs reçus de DETAIL_EVENEMENT).
 */
public class VueFormulaireEvenement extends VBox {
    private final AppClient app;
    private final String[] evenement;

    private final TextField nom = new TextField();
    private final TextField lieu = new TextField();
    private final DatePicker date = new DatePicker();
    private final TextField heure = new TextField("20:00");
    private final TextField prix = new TextField("0");
    private final ComboBox<String> type = new ComboBox<>();
    private final TextArea description = new TextArea();

    public VueFormulaireEvenement(AppClient app, String[] evenement) {
        this.app = app;
        this.evenement = evenement;

        type.getItems().addAll(Format.LIBELLES_TYPES);
        type.getSelectionModel().select(0);
        nom.setPrefWidth(380);
        date.setMaxWidth(Double.MAX_VALUE);         // aussi large que les autres champs de la colonne
        description.setPrefRowCount(4);
        description.setWrapText(true);

        // Modification : on remplit le formulaire avec les valeurs actuelles
        // evenement = idEvenement;nom;type;date;lieu;prix;description;role
        if (evenement != null) {
            LocalDateTime dateActuelle = LocalDateTime.parse(evenement[3]);
            nom.setText(evenement[1]);
            type.getSelectionModel().select(Format.type(evenement[2]));
            date.setValue(dateActuelle.toLocalDate());
            heure.setText(dateActuelle.toLocalTime().toString());
            lieu.setText(evenement[4]);
            prix.setText(evenement[5]);
            description.setText(evenement[6]);
        }

        // Grille : colonne, ligne
        GridPane grille = new GridPane();
        grille.setHgap(20);
        grille.setVgap(8);
        grille.add(new Label("Titre de l'événement"), 0, 0);
        grille.add(nom, 0, 1);
        grille.add(new Label("Adresse"), 0, 2);
        grille.add(lieu, 0, 3);
        grille.add(new Label("Date"), 0, 4);
        grille.add(date, 0, 5);
        grille.add(new Label("Heure (exemple : 20:00)"), 0, 6);
        grille.add(heure, 0, 7);

        grille.add(new Label("Description"), 1, 0);
        grille.add(description, 1, 1, 1, 3);        // occupe 3 lignes
        grille.add(new Label("Type"), 1, 4);
        grille.add(type, 1, 5);
        grille.add(new Label("Prix (€)"), 1, 6);
        grille.add(prix, 1, 7);

        Label titre = new Label(evenement == null ? "Créer un événement" : "Modifier l'événement");
        titre.getStyleClass().add(Styles.TITLE_2);

        Button valider = new Button(evenement == null ? "Créer" : "Enregistrer");
        valider.getStyleClass().add(Styles.ACCENT);
        valider.setOnAction(e -> valider());

        // Le formulaire est posé dans une carte blanche
        VBox carte = new VBox(20, grille, valider);
        carte.getStyleClass().add("carte");
        carte.setMaxWidth(900);

        getChildren().addAll(titre, carte);
        setSpacing(22);
        getStyleClass().add("page");
    }

    private void valider() {
        if (date.getValue() == null) {
            app.afficherErreur("Choisissez une date.");
            return;
        }
        LocalTime heureChoisie;
        try {
            heureChoisie = LocalTime.parse(heure.getText().trim());
        } catch (DateTimeParseException e) {
            app.afficherErreur("Heure invalide (exemple : 20:00).");
            return;
        }

        // Valeurs au format du protocole
        String typeChoisi = Format.TYPES[type.getSelectionModel().getSelectedIndex()];
        String dateIso = LocalDateTime.of(date.getValue(), heureChoisie).toString();    // 2027-01-15T20:00
        String prixSaisi = prix.getText().trim().replace(',', '.');                     // 2,5 -> 2.5
        String texte = description.getText().replace("\n", " ");                        // une requête = une seule ligne

        try {
            if (evenement == null) {
                // Réponse : OK|idEvenement
                String id = app.getServeur().envoyer("CREER_EVENEMENT", nom.getText(), typeChoisi, dateIso,
                        lieu.getText(), prixSaisi, texte).get(0)[0];
                app.afficherEvenement(id);
            } else {
                app.getServeur().envoyer("MODIFIER_EVENEMENT", evenement[0], nom.getText(), typeChoisi, dateIso,
                        lieu.getText(), prixSaisi, texte);
                app.afficherEvenement(evenement[0]);
            }
        } catch (ErreurServeurException e) {
            app.afficherErreur(e.getMessage());
        }
    }
}
