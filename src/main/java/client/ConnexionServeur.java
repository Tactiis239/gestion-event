package client;

import commun.ConfigReseau;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * La socket vers le serveur. Applique le protocole (doc/protocole.md) :
 * une requête envoyée = une ligne, une réponse reçue = une ligne.
 */
public class ConnexionServeur {
    private final Socket socket;
    private final BufferedReader entree;
    private final PrintWriter sortie;

    public ConnexionServeur(String adresse) throws IOException {
        socket = new Socket(adresse, ConfigReseau.port());
        // UTF-8 des deux côtés, comme le serveur
        entree = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        sortie = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
    }

    /**
     * Envoie COMMANDE;champ1;champ2;... et attend la réponse.
     * Renvoie les éléments de la réponse, chacun déjà découpé en champs :
     * "OK|1;Alice;Martin|2;Bob;Durand" donne [ ["1","Alice","Martin"], ["2","Bob","Durand"] ].
     * Si le serveur répond ERREUR|message, lève ErreurServeurException(message).
     */
    public List<String[]> envoyer(String commande, String... champs) {
        // 1. Construire la ligne de requête
        StringBuilder requete = new StringBuilder(commande);
        for (String champ : champs) {
            if (champ.contains(";") || champ.contains("|") || champ.contains("\n")) {
                throw new ErreurServeurException("Les caractères ; et | sont interdits dans les textes");
            }
            requete.append(";").append(champ);
        }

        // 2. L'envoyer et lire la ligne de réponse
        String reponse;
        try {
            sortie.println(requete);
            reponse = entree.readLine();
        } catch (IOException e) {
            throw new ErreurServeurException("Connexion au serveur perdue");
        }
        if (reponse == null) {
            throw new ErreurServeurException("Connexion au serveur perdue");
        }

        // 3. Découper la réponse : OK|élément|élément... ou ERREUR|message
        String[] elements = reponse.split("\\|", -1);      // | est échappé car split attend une expression régulière
        if (elements[0].equals("ERREUR")) {
            throw new ErreurServeurException(elements[1]);
        }
        List<String[]> resultat = new ArrayList<>();
        for (int i = 1; i < elements.length; i++) {
            resultat.add(elements[i].split(";", -1));       // -1 : garder les champs vides en fin d'élément
        }
        return resultat;
    }

    public void fermer() {
        try {
            socket.close();
        } catch (IOException e) {
            System.out.println("Fermeture de la connexion impossible : " + e.getMessage());
        }
    }
}
