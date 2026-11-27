package modele;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Message écrit par un participant sur un événement. */
public class Message {
    private int id;
    private final int idEvenement;
    private String contenu;
    private LocalDateTime date;
    private Personne envoyeur;

    /** Nouveau message associé à un événement déjà enregistré. */
    public Message(int id, int idEvenement, Personne envoyeur, String contenu, LocalDateTime date) {
        this(id, idEvenement, envoyeur, contenu, date, false);
    }

    /** Conservé pour les anciens appels ; ce message doit être associé avant l'insertion en base. */
    public Message(int id, Personne envoyeur, String contenu, LocalDateTime date) {
        this(id, 0, envoyeur, contenu, date, true);
    }

    private Message(int id, int idEvenement, Personne envoyeur, String contenu, LocalDateTime date,
                    boolean evenementAbsentAutorise) {
        if (idEvenement < 0 || (idEvenement == 0 && !evenementAbsentAutorise)) {
            throw new IllegalArgumentException("L'événement du message est obligatoire");
        }
        if (date == null) {
            throw new IllegalArgumentException("La date du message est obligatoire");
        }
        if (envoyeur == null) {
            throw new IllegalArgumentException("L'envoyeur est obligatoire");
        }
        if (contenu == null || contenu.isBlank()) {
            throw new IllegalArgumentException("Le message est vide");
        }
        this.id = id;
        this.idEvenement = idEvenement;
        this.envoyeur = envoyeur;
        this.contenu = contenu;
        this.date = date;
    }

    public String getContenu() {
        return contenu;
    }

    public String afficher() {
        return "[" + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "] "
                + envoyeur.getNomComplet() + " : " + contenu;
    }

    // Accesseurs

    public Personne getEnvoyeur() {
        return envoyeur;
    }

    public int getId() {
        return id;
    }

    public int getIdEvenement() {
        return idEvenement;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setId(int id) {
        if (this.id != 0) {
            throw new IllegalStateException("L'identifiant est déjà attribué");
        }
        this.id = id;
    }
}
