package serveur;

import modele.AccesRefuseException;
import modele.Besoin;
import modele.Consommable;
import modele.EtatMateriel;
import modele.Evenement;
import modele.Invitation;
import modele.Materiel;
import modele.MaterielLumiere;
import modele.MaterielSon;
import modele.Message;
import modele.Personne;
import modele.TypeEvenement;
import serveur.bdd.DaoException;
import serveur.dao.BesoinDao;
import serveur.dao.PersonneDao;
import serveur.service.Authentification;
import serveur.service.ServiceEvenement;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * Traite les requêtes d'un client selon le protocole (doc/protocole.md) :
 * une ligne reçue -> une ligne de réponse. Un objet Commandes par client connecté.
 */
public class Commandes {
    private static final String MAL_FORMEE = "Requête mal formée";

    private final Authentification authentification = new Authentification(new PersonneDao());
    private final ServiceEvenement service = new ServiceEvenement();

    /** La personne connectée sur cette socket ; null tant que CONNEXION n'a pas réussi. */
    private Personne connecte;

    /** Point d'entrée : transforme une ligne de requête en ligne de réponse. */
    public String traiter(String ligne) {
        if (ligne.contains("|")) {
            return "ERREUR|" + MAL_FORMEE;
        }
        try {
            return executer(ligne.split(";", -1));      // -1 : garder les champs vides en fin de ligne
        } catch (NumberFormatException | DateTimeParseException e) {
            return "ERREUR|" + MAL_FORMEE;              // nombre ou date illisible
        } catch (AccesRefuseException | IllegalArgumentException | IllegalStateException e) {
            return "ERREUR|" + e.getMessage();          // refus du modèle : le message est affiché tel quel
        } catch (DaoException e) {
            System.out.println("Erreur de base de données : " + e.getMessage());
            return "ERREUR|Erreur du serveur";
        }
    }

    private String executer(String[] champs) {
        String commande = champs[0];

        if (commande.equals("CONNEXION")) {
            return connexion(champs);
        }
        if (connecte == null) {
            return "ERREUR|Non connecté";
        }

        switch (commande) {
            case "LISTER_EVENEMENTS":    return listerEvenements(champs);
            case "CREER_EVENEMENT":      return creerEvenement(champs);
            case "DETAIL_EVENEMENT":     return detailEvenement(champs);
            case "MODIFIER_EVENEMENT":   return modifierEvenement(champs);
            case "INVITER":              return inviter(champs);
            case "REPONDRE_INVITATION":  return repondreInvitation(champs);
            case "LISTER_INVITES":       return listerInvites(champs);
            case "AJOUTER_ORGANISATEUR": return ajouterOrganisateur(champs);
            case "LISTER_ORGANISATEURS": return listerOrganisateurs(champs);
            case "LISTER_BESOINS":       return listerBesoins(champs);
            case "AJOUTER_BESOIN":       return ajouterBesoin(champs);
            case "SUPPRIMER_BESOIN":     return supprimerBesoin(champs);
            case "PRENDRE_BESOIN":       return prendreBesoin(champs);
            case "ATTRIBUER_BESOIN":     return attribuerBesoin(champs);
            case "BUDGET":               return budget(champs);
            case "LISTER_MESSAGES":      return listerMessages(champs);
            case "ENVOYER_MESSAGE":      return envoyerMessage(champs);
            default:                     return "ERREUR|Commande inconnue";
        }
    }

    // ------------------------------------------------------------ connexion

    /** CONNEXION;email;mdp */
    private String connexion(String[] champs) {
        exiger(champs, 3);
        connecte = authentification.connecter(champs[1], champs[2]);
        return "OK|" + connecte.getId() + ";" + connecte.getPrenom() + ";" + connecte.getNom();
    }

    // ------------------------------------------------------------ événements

    /** LISTER_EVENEMENTS */
    private String listerEvenements(String[] champs) {
        exiger(champs, 1);
        StringBuilder reponse = new StringBuilder("OK");
        for (Evenement e : service.listerEvenements(connecte)) {
            reponse.append("|").append(e.getId())
                    .append(";").append(e.getNom())
                    .append(";").append(e.getType())
                    .append(";").append(e.getDateEvenement())
                    .append(";").append(texte(e.getLieu()))
                    .append(";").append(service.roleDe(e, connecte));
        }
        return reponse.toString();
    }

    /** CREER_EVENEMENT;nom;type;date;lieu;prix;description */
    private String creerEvenement(String[] champs) {
        exiger(champs, 7);
        Evenement e = service.creerEvenement(connecte, champs[1], typeEvenement(champs[2]),
                LocalDateTime.parse(champs[3]), champs[4], Double.parseDouble(champs[5]), champs[6]);
        return "OK|" + e.getId();
    }

    /** DETAIL_EVENEMENT;idEvenement */
    private String detailEvenement(String[] champs) {
        exiger(champs, 2);
        Evenement e = service.charger(connecte, Integer.parseInt(champs[1]));
        return "OK|" + e.getId() + ";" + e.getNom() + ";" + e.getType() + ";" + e.getDateEvenement()
                + ";" + texte(e.getLieu()) + ";" + e.getPrix() + ";" + texte(e.getDescription())
                + ";" + service.roleDe(e, connecte);
    }

    /** MODIFIER_EVENEMENT;idEvenement;nom;type;date;lieu;prix;description */
    private String modifierEvenement(String[] champs) {
        exiger(champs, 8);
        service.modifierEvenement(connecte, Integer.parseInt(champs[1]), champs[2], typeEvenement(champs[3]),
                LocalDateTime.parse(champs[4]), champs[5], Double.parseDouble(champs[6]), champs[7]);
        return "OK";
    }

    // ------------------------------------------------------------ invitations et organisateurs

    /** INVITER;idEvenement;email */
    private String inviter(String[] champs) {
        exiger(champs, 3);
        service.inviter(connecte, Integer.parseInt(champs[1]), champs[2]);
        return "OK";
    }

    /** REPONDRE_INVITATION;idEvenement;ACCEPTER ou REFUSER */
    private String repondreInvitation(String[] champs) {
        exiger(champs, 3);
        if (!champs[2].equals("ACCEPTER") && !champs[2].equals("REFUSER")) {
            throw new IllegalArgumentException(MAL_FORMEE);
        }
        service.repondreInvitation(connecte, Integer.parseInt(champs[1]), champs[2].equals("ACCEPTER"));
        return "OK";
    }

    /** LISTER_INVITES;idEvenement */
    private String listerInvites(String[] champs) {
        exiger(champs, 2);
        Evenement e = service.chargerPourParticipant(connecte, Integer.parseInt(champs[1]));
        StringBuilder reponse = new StringBuilder("OK");
        for (Invitation invitation : e.getInvitations()) {
            Personne p = invitation.getInvite();
            reponse.append("|").append(p.getId())
                    .append(";").append(p.getPrenom())
                    .append(";").append(p.getNom())
                    .append(";").append(invitation.getStatut());
        }
        return reponse.toString();
    }

    /** AJOUTER_ORGANISATEUR;idEvenement;email */
    private String ajouterOrganisateur(String[] champs) {
        exiger(champs, 3);
        service.ajouterOrganisateur(connecte, Integer.parseInt(champs[1]), champs[2]);
        return "OK";
    }

    /** LISTER_ORGANISATEURS;idEvenement */
    private String listerOrganisateurs(String[] champs) {
        exiger(champs, 2);
        Evenement e = service.chargerPourParticipant(connecte, Integer.parseInt(champs[1]));
        StringBuilder reponse = new StringBuilder("OK");
        for (Personne p : e.getOrganisateurs()) {
            reponse.append("|").append(p.getId())
                    .append(";").append(p.getPrenom())
                    .append(";").append(p.getNom());
        }
        return reponse.toString();
    }

    // ------------------------------------------------------------ besoins et budget

    /** LISTER_BESOINS;idEvenement */
    private String listerBesoins(String[] champs) {
        exiger(champs, 2);
        Evenement e = service.chargerPourParticipant(connecte, Integer.parseInt(champs[1]));
        StringBuilder reponse = new StringBuilder("OK");
        for (Besoin b : e.getBesoins()) {
            reponse.append("|").append(decrire(b));
        }
        return reponse.toString();
    }

    /** Un besoin tel qu'il est envoyé au client : les champs communs, puis ceux de son type. */
    private String decrire(Besoin b) {
        String idAcheteur = "";
        String nomAcheteur = "";
        if (b.estAchete()) {
            idAcheteur = String.valueOf(b.getAcheteur().getId());
            nomAcheteur = b.getAcheteur().getNomComplet();
        }
        String texte = b.getId() + ";" + BesoinDao.typeDe(b) + ";" + b.getNom() + ";" + b.getPrix()
                + ";" + b.getQuantite() + ";" + b.calculerCout() + ";" + idAcheteur + ";" + nomAcheteur;

        if (b instanceof Consommable) {
            texte += ";" + ((Consommable) b).isPerissable();
        }
        if (b instanceof Materiel) {
            Materiel materiel = (Materiel) b;
            texte += ";" + materiel.isARendre() + ";" + materiel.getEtat();
        }
        if (b instanceof MaterielSon) {
            MaterielSon son = (MaterielSon) b;
            texte += ";" + son.getDecibels() + ";" + son.getPuissanceWatts();
        }
        if (b instanceof MaterielLumiere) {
            MaterielLumiere lumiere = (MaterielLumiere) b;
            texte += ";" + lumiere.getLumens() + ";" + texte(lumiere.getCouleur());
        }
        return texte;
    }

    /**
     * AJOUTER_BESOIN;idEvenement;CONSOMMABLE;nom;prix;quantite;perissable
     * AJOUTER_BESOIN;idEvenement;MATERIEL_SON;nom;prix;quantite;aRendre;etat;decibels;puissanceWatts
     * AJOUTER_BESOIN;idEvenement;MATERIEL_LUMIERE;nom;prix;quantite;aRendre;etat;lumens;couleur
     */
    private String ajouterBesoin(String[] champs) {
        if (champs.length < 3) {
            throw new IllegalArgumentException(MAL_FORMEE);
        }
        String type = champs[2];
        Besoin besoin;

        if (type.equals("CONSOMMABLE")) {
            exiger(champs, 7);
            besoin = new Consommable(0, champs[3], Double.parseDouble(champs[4]), Integer.parseInt(champs[5]),
                    booleen(champs[6]));
        } else if (type.equals("MATERIEL_SON")) {
            exiger(champs, 10);
            besoin = new MaterielSon(0, champs[3], Double.parseDouble(champs[4]), Integer.parseInt(champs[5]),
                    booleen(champs[6]), etatMateriel(champs[7]),
                    Integer.parseInt(champs[8]), Integer.parseInt(champs[9]));
        } else if (type.equals("MATERIEL_LUMIERE")) {
            exiger(champs, 10);
            besoin = new MaterielLumiere(0, champs[3], Double.parseDouble(champs[4]), Integer.parseInt(champs[5]),
                    booleen(champs[6]), etatMateriel(champs[7]),
                    Integer.parseInt(champs[8]), champs[9]);
        } else {
            throw new IllegalArgumentException(MAL_FORMEE);
        }

        service.ajouterBesoin(connecte, Integer.parseInt(champs[1]), besoin);
        return "OK|" + besoin.getId();
    }

    /** SUPPRIMER_BESOIN;idEvenement;idBesoin */
    private String supprimerBesoin(String[] champs) {
        exiger(champs, 3);
        service.supprimerBesoin(connecte, Integer.parseInt(champs[1]), Integer.parseInt(champs[2]));
        return "OK";
    }

    /** PRENDRE_BESOIN;idEvenement;idBesoin */
    private String prendreBesoin(String[] champs) {
        exiger(champs, 3);
        service.prendreBesoin(connecte, Integer.parseInt(champs[1]), Integer.parseInt(champs[2]));
        return "OK";
    }

    /** ATTRIBUER_BESOIN;idEvenement;idBesoin;idPersonne */
    private String attribuerBesoin(String[] champs) {
        exiger(champs, 4);
        service.attribuerBesoin(connecte, Integer.parseInt(champs[1]), Integer.parseInt(champs[2]),
                Integer.parseInt(champs[3]));
        return "OK";
    }

    /** BUDGET;idEvenement */
    private String budget(String[] champs) {
        exiger(champs, 2);
        Evenement e = service.chargerPourParticipant(connecte, Integer.parseInt(champs[1]));
        return "OK|" + e.calculerBudget();
    }

    // ------------------------------------------------------------ messages

    /** LISTER_MESSAGES;idEvenement */
    private String listerMessages(String[] champs) {
        exiger(champs, 2);
        Evenement e = service.chargerPourParticipant(connecte, Integer.parseInt(champs[1]));
        StringBuilder reponse = new StringBuilder("OK");
        for (Message m : e.getMessages()) {
            reponse.append("|").append(m.getId())
                    .append(";").append(m.getDate())
                    .append(";").append(m.getEnvoyeur().getNomComplet())
                    .append(";").append(m.getContenu());
        }
        return reponse.toString();
    }

    /** ENVOYER_MESSAGE;idEvenement;contenu */
    private String envoyerMessage(String[] champs) {
        exiger(champs, 3);
        Message m = service.envoyerMessage(connecte, Integer.parseInt(champs[1]), champs[2]);
        return "OK|" + m.getId();
    }

    // ------------------------------------------------------------ lecture des champs

    /** Vérifie que la requête a exactement le nombre de champs attendu (commande comprise). */
    private static void exiger(String[] champs, int nombre) {
        if (champs.length != nombre) {
            throw new IllegalArgumentException(MAL_FORMEE);
        }
    }

    /** Un texte absent en base (null) est envoyé comme un champ vide. */
    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }

    private static boolean booleen(String valeur) {
        if (valeur.equals("true")) {
            return true;
        }
        if (valeur.equals("false")) {
            return false;
        }
        throw new IllegalArgumentException(MAL_FORMEE);
    }

    private static TypeEvenement typeEvenement(String valeur) {
        for (TypeEvenement type : TypeEvenement.values()) {
            if (type.name().equals(valeur)) {
                return type;
            }
        }
        throw new IllegalArgumentException(MAL_FORMEE);
    }

    private static EtatMateriel etatMateriel(String valeur) {
        for (EtatMateriel etat : EtatMateriel.values()) {
            if (etat.name().equals(valeur)) {
                return etat;
            }
        }
        throw new IllegalArgumentException(MAL_FORMEE);
    }
}
