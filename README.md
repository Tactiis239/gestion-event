# Gestion d'événements

Application client/serveur en Java pour organiser un événement (anniversaire, mariage, soirée…) :
invitations, besoins à acheter et budget. Projet de POO, 3A FISA Info, groupe G1.

Le détail est dans le [cahier des charges](doc/cahier-des-charges.md).

## Lancer

Prérequis : JDK 17+, Maven.

```
cp src/main/resources/db.properties.example src/main/resources/db.properties
mvn compile exec:java
```

Pour l'instant, `serveur.Main` crée la base SQLite, affiche le nombre de lignes de chaque table et teste les DAO.
`serveur.Serveur` lance le serveur de sockets (port 5001), qui répond aux commandes du [protocole](doc/protocole.md).
`client.LanceurClient` lance le client JavaFX ; `client.ClientConsole` permet de taper les commandes à la main.
Ces classes se lancent depuis l'IDE (clic droit sur la classe > Run) : d'abord `Serveur`, puis `LanceurClient`.

Le client peut aussi se lancer avec `mvn compile javafx:run`.
Pour ouvrir deux clients dans IntelliJ, cocher *Allow multiple instances* dans la configuration de lancement.
L'adresse et le port du serveur sont dans `src/main/resources/reseau.properties` (`localhost` et `5001` par défaut), lus par le serveur et par les clients.
Pour joindre un serveur sur une autre machine, y mettre son adresse IP, ou la donner en argument du programme client (par exemple `192.168.1.42`).

Comptes de test (mot de passe `motdepasse`) : `alice@example.org`, `bob@example.org`, `chloe@example.org`, `david@example.org`.

## Structure

| Dossier | Contenu |
|---|---|
| `src/main/java/modele/` | Classes métier |
| `src/main/java/client/` | Client JavaFX : connexion au serveur (`ConnexionServeur`), une classe `Vue...` par page |
| `src/main/resources/client/` | Feuille de style du client et photos (`images/`, une par type d'événement, source : Unsplash) |
| `src/main/java/serveur/` | Serveur de sockets, accès à la base (`bdd`, `dao`), services (`service`) |
| `src/main/resources/` | Scripts SQL et modèle de configuration |
| `doc/` | Cahier des charges, diagramme de classes (`uml/`), MCD et MLD (`bdd/`) |
