package serveur.dao;

import modele.Besoin;
import modele.Consommable;
import modele.EtatMateriel;
import modele.MaterielLumiere;
import modele.MaterielSon;
import modele.Personne;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lit les besoins dans la table besoin.
 * Pour l'instant : lecture seule (les écritures restent à faire).
 */
public class BesoinDao {

    /** Récupère les besoins d'un événement. participants sert à retrouver l'acheteur de chaque besoin. */
    static List<Besoin> trouverParEvenement(Connection c, int idEvenement, List<Personne> participants)
            throws SQLException {
        List<Besoin> besoins = new ArrayList<>();

        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM besoin WHERE id_evenement = ? ORDER BY id_besoin")) {
            ps.setInt(1, idEvenement);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Besoin besoin = lire(rs);

                    // id_acheteur vaut NULL (lu comme 0) tant que personne n'a pris le besoin en charge
                    int idAcheteur = rs.getInt("id_acheteur");
                    for (Personne p : participants) {
                        if (p.getId() == idAcheteur) {
                            besoin.acheter(p);
                        }
                    }
                    besoins.add(besoin);
                }
            }
        }
        return besoins;
    }

    /** Base -> objet : la colonne type_besoin dit quelle classe créer. */
    private static Besoin lire(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_besoin");
        String nom = rs.getString("nom");
        double prix = rs.getDouble("prix");
        int quantite = rs.getInt("quantite");
        String type = rs.getString("type_besoin");

        if (type.equals("CONSOMMABLE")) {
            return new Consommable(id, nom, prix, quantite, rs.getBoolean("perissable"));
        }

        // Les deux autres types sont du matériel
        boolean aRendre = rs.getBoolean("a_rendre");
        EtatMateriel etat = EtatMateriel.valueOf(rs.getString("etat"));

        if (type.equals("MATERIEL_SON")) {
            return new MaterielSon(id, nom, prix, quantite, aRendre, etat,
                    rs.getInt("decibels"), rs.getInt("puissance_watts"));
        }
        return new MaterielLumiere(id, nom, prix, quantite, aRendre, etat,
                rs.getInt("lumens"), rs.getString("couleur"));
    }
}
