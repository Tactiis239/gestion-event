package client;

import commun.ConfigReseau;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Petit client en ligne de commande pour tester le serveur à la main, en attendant le client JavaFX.
 * On tape une requête du protocole (doc/protocole.md), la réponse du serveur s'affiche.
 */
public class ClientConsole {

    public static void main(String[] args) throws IOException {
        try (Socket socket = new Socket(ConfigReseau.adresse(), ConfigReseau.port())) {
            BufferedReader serveur = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter versServeur = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            BufferedReader clavier = new BufferedReader(new InputStreamReader(System.in));

            System.out.println("Connecté au serveur. Tapez une requête (ligne vide pour quitter).");
            String requete;
            while ((requete = clavier.readLine()) != null && !requete.isBlank()) {
                versServeur.println(requete);
                System.out.println(serveur.readLine());
            }
        }
    }
}
