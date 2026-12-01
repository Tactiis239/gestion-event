package client;

/** Levée quand le serveur répond ERREUR|..., ou quand il ne répond plus. Le message est à afficher tel quel. */
public class ErreurServeurException extends RuntimeException {

    public ErreurServeurException(String message) {
        super(message);
    }
}
