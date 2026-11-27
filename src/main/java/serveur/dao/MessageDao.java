package serveur.dao;

import modele.Message;
import modele.Personne;
import serveur.bdd.ConnexionBD;
import serveur.bdd.DaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Fait le lien entre les objets Message et la table message. */
public class MessageDao implements Dao<Message> {

    private static final String SELECT_MESSAGES = """
            SELECT m.*, p.id_personne, p.nom, p.prenom, p.telephone, p.email, p.mdp_hash, p.date_naissance
            FROM message m
            JOIN personne p ON p.id_personne = m.id_envoyeur
            """;

    private static Message lire(ResultSet rs) throws SQLException {
        return new Message(
                rs.getInt("id_message"),
                rs.getInt("id_evenement"),
                PersonneDao.lire(rs),
                rs.getString("contenu"),
                LocalDateTime.parse(rs.getString("date"))
        );
    }

    @Override
    public Optional<Message> trouver(int id) {
        return chercherUnMessage(SELECT_MESSAGES + " WHERE m.id_message = ?", id);
    }

    @Override
    public List<Message> trouverTous() {
        return chercherTous(SELECT_MESSAGES + " ORDER BY m.date, m.id_message", null);
    }

    /** Récupère les messages d'un événement dans l'ordre chronologique. */
    public List<Message> trouverParEvenement(int idEvenement) {
        return chercherTous(SELECT_MESSAGES + " WHERE m.id_evenement = ? ORDER BY m.date, m.id_message",
                idEvenement);
    }

    @Override
    public int creer(Connection c, Message message) {
        if (message.getIdEvenement() <= 0) {
            throw new IllegalArgumentException("Le message doit être associé à un événement");
        }
        if (message.getId() != 0) {
            throw new IllegalArgumentException("Le message possède déjà un identifiant");
        }

        String sql = "INSERT INTO message (contenu, date, id_evenement, id_envoyeur) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, message.getContenu());
            ps.setString(2, message.getDate().toString());
            ps.setInt(3, message.getIdEvenement());
            ps.setInt(4, message.getEnvoyeur().getId());
            ps.executeUpdate();

            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new DaoException("La base n'a pas retourné l'identifiant du message", null);
                }
                message.setId(cles.getInt(1));
            }
            return message.getId();
        } catch (SQLException e) {
            throw new DaoException("Création du message impossible", e);
        }
    }

    @Override
    public void supprimer(Connection c, int id) {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM message WHERE id_message = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Suppression du message impossible", e);
        }
    }

    private Optional<Message> chercherUnMessage(String sql, int valeur) {
        try (Connection c = ConnexionBD.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, valeur);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Recherche du message impossible", e);
        }
    }

    private List<Message> chercherTous(String sql, Integer idEvenement) {
        List<Message> messages = new ArrayList<>();
        try (Connection c = ConnexionBD.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (idEvenement != null) {
                ps.setInt(1, idEvenement);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    messages.add(lire(rs));
                }
            }
            return messages;
        } catch (SQLException e) {
            throw new DaoException("Lecture des messages impossible", e);
        }
    }
}
