package serveur.service;

import modele.AccesRefuseException;
import modele.Besoin;
import modele.Evenement;
import modele.Invitation;
import modele.Message;
import modele.Personne;
import modele.StatutInvitation;
import modele.TypeEvenement;
import serveur.bdd.Transaction;
import serveur.dao.BesoinDao;
import serveur.dao.EvenementDao;
import serveur.dao.InvitationDao;
import serveur.dao.MessageDao;
import serveur.dao.PersonneDao;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Les actions possibles sur les événements.
 * Chaque action suit le même chemin : charger l'événement depuis la base,
 * appeler le modèle (qui vérifie les droits), puis enregistrer le changement.
 * Si le modèle refuse, une exception est levée avant l'écriture : rien n'est enregistré.
 */
public class ServiceEvenement {
    private final PersonneDao personnes = new PersonneDao();
    private final EvenementDao evenements = new EvenementDao();
    private final InvitationDao invitations = new InvitationDao();
    private final BesoinDao besoins = new BesoinDao();
    private final MessageDao messages = new MessageDao();

    // ------------------------------------------------------------ lectures

    public List<Evenement> listerEvenements(Personne connecte) {
        return evenements.trouverParPersonne(connecte.getId());
    }

    /** Charge un événement que la personne a le droit de voir : elle l'organise ou y est invitée. */
    public Evenement charger(Personne connecte, int idEvenement) {
        Evenement evenement = evenements.trouver(idEvenement).orElse(null);
        if (evenement == null || roleDe(evenement, connecte) == null) {
            throw new IllegalArgumentException("Événement introuvable");
        }
        return evenement;
    }

    /** Charge un événement pour en lire le contenu (invités, besoins, budget, messages) : réservé aux participants. */
    public Evenement chargerPourParticipant(Personne connecte, int idEvenement) {
        Evenement evenement = charger(connecte, idEvenement);
        if (!evenement.estParticipant(connecte)) {
            throw new AccesRefuseException("réservé aux participants de l'événement");
        }
        return evenement;
    }

    /** ORGANISATEUR, ou le statut de l'invitation de la personne ; null si elle n'a aucun lien avec l'événement. */
    public String roleDe(Evenement evenement, Personne personne) {
        if (evenement.estOrganisateur(personne)) {
            return "ORGANISATEUR";
        }
        for (Invitation invitation : evenement.getInvitations()) {
            if (invitation.getInvite().equals(personne)) {
                return invitation.getStatut().toString();
            }
        }
        return null;
    }

    // ------------------------------------------------------------ événements

    public Evenement creerEvenement(Personne connecte, String nom, TypeEvenement type, LocalDateTime date,
                                    String lieu, double prix, String description) {
        Evenement evenement = new Evenement(0, connecte, nom, lieu, prix, null, description, date, type);
        Transaction.executerSansRetour(c -> evenements.creer(c, evenement));
        return evenement;
    }

    public void modifierEvenement(Personne connecte, int idEvenement, String nom, TypeEvenement type,
                                  LocalDateTime date, String lieu, double prix, String description) {
        Evenement evenement = charger(connecte, idEvenement);
        evenement.modifier(connecte, nom, lieu, prix, description, date, type);
        Transaction.executerSansRetour(c -> evenements.modifier(c, evenement));
    }

    // ------------------------------------------------------------ invitations et organisateurs

    public void inviter(Personne connecte, int idEvenement, String email) {
        Evenement evenement = charger(connecte, idEvenement);
        Personne invite = trouverParEmail(email);
        Invitation invitation = evenement.inviter(connecte, invite);
        Transaction.executerSansRetour(c -> invitations.creer(c, idEvenement, invitation));
    }

    public void repondreInvitation(Personne connecte, int idEvenement, boolean accepte) {
        Evenement evenement = charger(connecte, idEvenement);
        evenement.repondreInvitation(connecte, accepte);

        StatutInvitation statut = accepte ? StatutInvitation.ACCEPTEE : StatutInvitation.REFUSEE;
        Transaction.executerSansRetour(c -> invitations.modifierStatut(c, idEvenement, connecte.getId(), statut));
    }

    public void ajouterOrganisateur(Personne connecte, int idEvenement, String email) {
        Evenement evenement = charger(connecte, idEvenement);
        Personne nouveau = trouverParEmail(email);
        boolean dejaOrganisateur = evenement.estOrganisateur(nouveau);

        evenement.ajouterOrganisateur(connecte, nouveau);
        if (dejaOrganisateur) {
            throw new IllegalStateException("Cette personne est déjà organisatrice");
        }
        Transaction.executerSansRetour(c -> evenements.ajouterOrganisateur(c, idEvenement, nouveau.getId()));
    }

    // ------------------------------------------------------------ besoins

    public void ajouterBesoin(Personne connecte, int idEvenement, Besoin besoin) {
        Evenement evenement = charger(connecte, idEvenement);
        evenement.ajouterBesoin(connecte, besoin);
        Transaction.executerSansRetour(c -> besoins.creer(c, idEvenement, besoin));
    }

    public void supprimerBesoin(Personne connecte, int idEvenement, int idBesoin) {
        Evenement evenement = charger(connecte, idEvenement);
        Besoin besoin = trouverBesoin(evenement, idBesoin);
        evenement.supprimerBesoin(connecte, besoin);
        Transaction.executerSansRetour(c -> besoins.supprimer(c, idBesoin));
    }

    public void prendreBesoin(Personne connecte, int idEvenement, int idBesoin) {
        Evenement evenement = charger(connecte, idEvenement);
        Besoin besoin = trouverBesoin(evenement, idBesoin);
        evenement.prendreEnCharge(connecte, besoin);
        Transaction.executerSansRetour(c -> besoins.modifierAcheteur(c, idBesoin, connecte.getId()));
    }

    public void attribuerBesoin(Personne connecte, int idEvenement, int idBesoin, int idAcheteur) {
        Evenement evenement = charger(connecte, idEvenement);
        Besoin besoin = trouverBesoin(evenement, idBesoin);
        Personne acheteur = personnes.trouver(idAcheteur).orElse(null);
        evenement.attribuerBesoin(connecte, besoin, acheteur);
        Transaction.executerSansRetour(c -> besoins.modifierAcheteur(c, idBesoin, idAcheteur));
    }

    // ------------------------------------------------------------ messages

    public Message envoyerMessage(Personne connecte, int idEvenement, String contenu) {
        Evenement evenement = charger(connecte, idEvenement);
        // Date à la minute près, comme dans le protocole
        LocalDateTime maintenant = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        Message message = new Message(0, idEvenement, connecte, contenu, maintenant);
        evenement.envoyerMessage(message);
        Transaction.executerSansRetour(c -> messages.creer(c, message));
        return message;
    }

    // ------------------------------------------------------------ recherches

    private Personne trouverParEmail(String email) {
        Personne personne = personnes.trouverParEmail(email).orElse(null);
        if (personne == null) {
            throw new IllegalArgumentException("Aucun compte avec cet e-mail");
        }
        return personne;
    }

    private Besoin trouverBesoin(Evenement evenement, int idBesoin) {
        for (Besoin besoin : evenement.getBesoins()) {
            if (besoin.getId() == idBesoin) {
                return besoin;
            }
        }
        throw new IllegalArgumentException("Besoin introuvable");
    }
}
