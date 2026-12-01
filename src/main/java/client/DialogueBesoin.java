package client;

import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/**
 * Fenêtre "Ajouter un besoin". Les derniers champs changent selon le type choisi,
 * comme dans le protocole : consommable, matériel son ou matériel lumière.
 */
public class DialogueBesoin extends Dialog<ButtonType> {
    private static final String[] TYPES = {"CONSOMMABLE", "MATERIEL_SON", "MATERIEL_LUMIERE"};

    private final TextField nom = new TextField();
    private final TextField prix = new TextField();
    private final TextField quantite = new TextField("1");
    private final ComboBox<String> type = new ComboBox<>();

    // Consommable
    private final CheckBox perissable = new CheckBox("Périssable");
    // Matériel (son et lumière)
    private final CheckBox aRendre = new CheckBox("À rendre après l'événement");
    private final ComboBox<String> etat = new ComboBox<>();
    // Matériel son
    private final TextField decibels = new TextField();
    private final TextField puissance = new TextField();
    // Matériel lumière
    private final TextField lumens = new TextField();
    private final TextField couleur = new TextField();

    /** La partie du formulaire qui dépend du type. */
    private final VBox champsDuType = new VBox(8);

    public DialogueBesoin() {
        setTitle("Ajouter un besoin");
        setHeaderText("Ajouter un besoin");

        type.getItems().addAll("Consommable", "Matériel son", "Matériel lumière");
        type.getSelectionModel().select(0);
        type.setOnAction(e -> afficherChampsDuType());

        etat.getItems().addAll("NEUF", "BON", "USE", "HORS_SERVICE");
        etat.getSelectionModel().select("BON");

        VBox contenu = new VBox(8,
                new Label("Nom"), nom,
                new Label("Prix à l'unité (€)"), prix,
                new Label("Quantité"), quantite,
                new Label("Type"), type,
                champsDuType);
        afficherChampsDuType();

        getDialogPane().setContent(contenu);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    }

    private void afficherChampsDuType() {
        int choix = type.getSelectionModel().getSelectedIndex();
        champsDuType.getChildren().clear();

        if (choix == 0) {
            champsDuType.getChildren().add(perissable);
        } else if (choix == 1) {
            champsDuType.getChildren().addAll(aRendre, new Label("État"), etat,
                    new Label("Décibels"), decibels, new Label("Puissance (watts)"), puissance);
        } else {
            champsDuType.getChildren().addAll(aRendre, new Label("État"), etat,
                    new Label("Lumens"), lumens, new Label("Couleur"), couleur);
        }

        // La fenêtre s'agrandit ou rétrécit pour suivre son contenu
        if (getDialogPane().getScene() != null) {
            getDialogPane().getScene().getWindow().sizeToScene();
        }
    }

    /**
     * Les champs de la requête AJOUTER_BESOIN, dans l'ordre du protocole :
     * idEvenement;CONSOMMABLE;nom;prix;quantite;perissable
     * idEvenement;MATERIEL_SON;nom;prix;quantite;aRendre;etat;decibels;puissanceWatts
     * idEvenement;MATERIEL_LUMIERE;nom;prix;quantite;aRendre;etat;lumens;couleur
     */
    public String[] champs(String idEvenement) {
        int choix = type.getSelectionModel().getSelectedIndex();
        String prixSaisi = prix.getText().trim().replace(',', '.');
        String quantiteSaisie = quantite.getText().trim();

        if (choix == 0) {
            return new String[] {idEvenement, TYPES[0], nom.getText(), prixSaisi, quantiteSaisie,
                    String.valueOf(perissable.isSelected())};
        }
        if (choix == 1) {
            return new String[] {idEvenement, TYPES[1], nom.getText(), prixSaisi, quantiteSaisie,
                    String.valueOf(aRendre.isSelected()), etat.getValue(),
                    decibels.getText().trim(), puissance.getText().trim()};
        }
        return new String[] {idEvenement, TYPES[2], nom.getText(), prixSaisi, quantiteSaisie,
                String.valueOf(aRendre.isSelected()), etat.getValue(),
                lumens.getText().trim(), couleur.getText()};
    }
}
