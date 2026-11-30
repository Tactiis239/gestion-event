package serveur.dao;

import modele.Invitation;
import modele.StatutInvitation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Lit les invitations dans la table invitation.
 * Pour l'instant : lecture seule (les écritures restent à faire).
 */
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
}
