package serveur;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Dialogue avec un client, dans son propre thread : lit une requête par ligne et renvoie la réponse. */
public class GestionClient implements Runnable {
    private final Socket socket;

    public GestionClient(Socket s) {
        this.socket = s;
    }

    @Override
    public void run() {
        try {
            // UTF-8 des deux côtés, sinon les accents sont abîmés selon la machine
            BufferedReader br = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter pw = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);

            // Un objet Commandes par client : il retient la personne connectée sur cette socket
            Commandes commandes = new Commandes();

            String ligne;
            while ((ligne = br.readLine()) != null) {
                pw.println(commandes.traiter(ligne));
            }
        } catch (IOException e) {
            System.out.println("Erreur avec un client : " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                System.out.println("Fermeture de la connexion impossible : " + e.getMessage());
            }
        }
    }
}
