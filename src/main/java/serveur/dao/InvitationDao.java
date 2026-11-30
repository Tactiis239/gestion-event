package serveur.dao;

import modele.Invitation;
import modele.StatutInvitation;
import serveur.bdd.DaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Fait le lien entre les objets Invitation et la table invitation. */
public class InvitationDao {

    /** Récupère les invitations d'un événement, de la plus ancienne à la plus récente. */
    static List<Invitation> trouverParEvenement(Connection c, int idEvenement) throws SQLException {
        String sql = """
                SELECT i.statut, i.date_invitation, p.*
                FROM invitation i
                JOIN personne p ON p.id_personne = i.id_personne
                WHERE i.id_evenement = ?
                ORDER BY i.date_invitation
                """;
        List<Invitation> invitations = new ArrayList<>();

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idEvenement);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    invitations.add(new Invitation(
                            PersonneDao.lire(rs),
                            StatutInvitation.valueOf(rs.getString("statut")),
                            LocalDateTime.parse(rs.getString("date_invitation"))));
                }
            }
        }
        return invitations;
    }

    /** Enregistre une nouvelle invitation à un événement. */
    public void creer(Connection c, int idEvenement, Invitation invitation) {
        String sql = "INSERT INTO invitation (id_evenement, id_personne, statut, date_invitation) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idEvenement);
            ps.setInt(2, invitation.getInvite().getId());
            ps.setString(3, invitation.getStatut().toString());
            ps.setString(4, invitation.getDateInvitation().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Création de l'invitation impossible", e);
        }
    }

    /** Enregistre la réponse d'un invité (acceptée ou refusée). */
    public void modifierStatut(Connection c, int idEvenement, int idPersonne, StatutInvitation statut) {
        String sql = "UPDATE invitation SET statut = ? WHERE id_evenement = ? AND id_personne = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, statut.toString());
            ps.setInt(2, idEvenement);
            ps.setInt(3, idPersonne);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Modification de l'invitation impossible", e);
        }
    }
}
