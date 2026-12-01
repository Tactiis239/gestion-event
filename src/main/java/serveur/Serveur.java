package serveur;

import commun.ConfigReseau;
import serveur.bdd.InitBase;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/** Serveur multi-clients : un thread par client connecté. */
public class Serveur {
    private static final int PORT = ConfigReseau.port();

    public static void main(String[] args) throws IOException {
        // La base doit exister avant d'accepter des clients
        InitBase.initialiser();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Serveur démarré sur le port " + PORT);

            while (true) {
                Socket s = serverSocket.accept();

                new Thread(new GestionClient(s)).start();
            }
        }
    }
}
