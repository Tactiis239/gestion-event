package serveur;

import modele.Personne;
import modele.Evenement;
import modele.Message;
import serveur.bdd.ConnexionBD;
import serveur.bdd.InitBase;
import serveur.dao.PersonneDao;
import serveur.service.Authentification;
import serveur.dao.EvenementDao;
import serveur.dao.MessageDao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Point d'entrée provisoire : crée la base et affiche le nombre de lignes de chaque table. */
public class Main {

    private static final String[] TABLES = {"personne", "evenement", "organiser", "invitation", "besoin", "message"};

    public static void main(String[] args) throws SQLException {
        InitBase.initialiser();
        System.out.println("Base prête :");
        try (Connection c = ConnexionBD.get(); Statement st = c.createStatement()) {
            for (String table : TABLES) {
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
                    rs.next();
                    System.out.println("  " + table + " : " + rs.getInt(1) + " ligne(s)");
                }
            }
        }

        // --- Test PersonneDao ---
        PersonneDao personnes = new PersonneDao();
        System.out.println("\nPersonneDao :");
        System.out.println("  par e-mail : " + personnes.trouverParEmail("alice@example.org").map(Personne::getNomComplet).orElse("introuvable"));
        System.out.println("  par id 2   : " + personnes.trouver(2).map(Personne::getNomComplet).orElse("introuvable"));
        System.out.println("  id 999     : " + personnes.trouver(999).map(Personne::getNomComplet).orElse("introuvable"));
        System.out.println("  connexion  : " + personnes.trouverParEmail("alice@example.org").get().seConnecter("alice@example.org", "motdepasse"));
        System.out.println("  tous       : " + personnes.trouverTous().size() + " personne(s)");

        Authentification authentification = new Authentification(personnes);

        try {
            Personne personne = authentification.connecter("alice@example.org", "vrai_mdp");
            System.out.println("Connecté en tant que " + personne.getNomComplet());
        } catch (Exception e) {
            System.out.println(e.toString());
            System.out.println("Échec de la connexion (mail ou mot de passe incorrect)");
        }

        try {
            Personne personne = authentification.connecter("alice@example.com", "motdepasse");
            System.out.println("Connecté en tant que " + personne.getNomComplet());
        } catch (Exception e) {
            System.out.println(e.toString());
            System.out.println("Échec de la connexion (mail ou mot de passe incorrect)");
        }

        try {
            Personne personne = authentification.connecter("alice@example.org", "motdepasse");
            System.out.println("Connecté en tant que " + personne.getNomComplet());
        } catch (Exception e) {
            System.out.println(e.toString());
            System.out.println("Échec de la connexion (mail ou mot de passe incorrect)");
        }

        // --- Test EvenementDao ---
        EvenementDao evenements = new EvenementDao();
        System.out.println("\nEvenementDao :");
        System.out.println("  par id 1   : " + evenements.trouver(1).map(Evenement::getNom).orElse("introuvable"));
        System.out.println("  id 999     : " + evenements.trouver(999).map(Evenement::getNom).orElse("introuvable"));
        System.out.println("  tous       : " + evenements.trouverTous().size() + " événement(s)");

        // L'événement est rechargé en entier, et les personnes sont reconnues même relues séparément
        Evenement anniversaire = evenements.trouver(1).get();
        Personne chloe = personnes.trouverParEmail("chloe@example.org").get();
        Personne david = personnes.trouverParEmail("david@example.org").get();
        Personne alice = personnes.trouverParEmail("alice@example.org").get();
        System.out.println("  invitations : " + anniversaire.getInvitations().size()
                + ", besoins : " + anniversaire.getBesoins().size()
                + ", messages : " + anniversaire.getMessages().size());
        System.out.println("  budget     : " + anniversaire.calculerBudget() + " €");
        System.out.println("  Chloé organisatrice : " + anniversaire.estOrganisateur(chloe));
        System.out.println("  David participant   : " + anniversaire.estParticipant(david));
        System.out.println("  Alice participante  : " + anniversaire.estParticipant(alice) + " (n'a pas encore répondu)");

        // --- Test MessageDao ---
        MessageDao messages = new MessageDao();
        System.out.println("\nMessageDao :");
        System.out.println("  par id 1   : " + messages.trouver(1).map(Message::getContenu).orElse("introuvable"));
        System.out.println("  id 999     : " + messages.trouver(999).map(Message::getContenu).orElse("introuvable"));
        System.out.println("  tous       : " + messages.trouverTous().size() + " message(s)");
        System.out.println("  par événement 1 : " + messages.trouverParEvenement(1).size() + " message(s)");
        System.out.println("  par événement 999 : " + messages.trouverParEvenement(999).size() + " message(s)");
    }
}
