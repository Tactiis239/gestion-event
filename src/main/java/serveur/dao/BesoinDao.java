package serveur.dao;

import modele.Besoin;
import modele.Consommable;
import modele.EtatMateriel;
import modele.Materiel;
import modele.MaterielLumiere;
import modele.MaterielSon;
import modele.Personne;
import serveur.bdd.DaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Fait le lien entre les objets Besoin et la table besoin. */
public class BesoinDao {

    /** Valeur de la colonne type_besoin pour un besoin donné. */
    public static String typeDe(Besoin besoin) {
        if (besoin instanceof Consommable) {
            return "CONSOMMABLE";
        }
        if (besoin instanceof MaterielSon) {
            return "MATERIEL_SON";
        }
        return "MATERIEL_LUMIERE";
    }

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

    /** Objet -> base : INSERT, puis on donne au besoin l'id choisi par la base. */
    public int creer(Connection c, int idEvenement, Besoin besoin) {
        String sql = "INSERT INTO besoin (nom, prix, quantite, type_besoin, id_evenement, "
                + "perissable, a_rendre, etat, decibels, puissance_watts, lumens, couleur) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, besoin.getNom());
            ps.setDouble(2, besoin.getPrix());
            ps.setInt(3, besoin.getQuantite());
            ps.setString(4, typeDe(besoin));
            ps.setInt(5, idEvenement);

            // Colonnes propres à un type : NULL par défaut, puis on remplit celles du type du besoin
            for (int i = 6; i <= 12; i++) {
                ps.setObject(i, null);
            }
            if (besoin instanceof Consommable) {
                ps.setBoolean(6, ((Consommable) besoin).isPerissable());
            }
            if (besoin instanceof Materiel) {
                Materiel materiel = (Materiel) besoin;
                ps.setBoolean(7, materiel.isARendre());
                ps.setString(8, materiel.getEtat().toString());
            }
            if (besoin instanceof MaterielSon) {
                MaterielSon son = (MaterielSon) besoin;
                ps.setInt(9, son.getDecibels());
                ps.setInt(10, son.getPuissanceWatts());
            }
            if (besoin instanceof MaterielLumiere) {
                MaterielLumiere lumiere = (MaterielLumiere) besoin;
                ps.setInt(11, lumiere.getLumens());
                ps.setString(12, lumiere.getCouleur());
            }
            ps.executeUpdate();

            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new DaoException("La base n'a pas retourné l'identifiant du besoin", null);
                }
                besoin.setId(cles.getInt(1));
            }
            return besoin.getId();
        } catch (SQLException e) {
            throw new DaoException("Création du besoin impossible", e);
        }
    }

    public void supprimer(Connection c, int idBesoin) {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM besoin WHERE id_besoin = ?")) {
            ps.setInt(1, idBesoin);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Suppression du besoin impossible", e);
        }
    }

    /** Enregistre la personne qui prend le besoin en charge. */
    public void modifierAcheteur(Connection c, int idBesoin, int idAcheteur) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE besoin SET id_acheteur = ? WHERE id_besoin = ?")) {
            ps.setInt(1, idAcheteur);
            ps.setInt(2, idBesoin);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Enregistrement de l'acheteur impossible", e);
        }
    }
}
