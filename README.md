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
En attendant le client JavaFX, `client.ClientConsole` permet de taper ces commandes à la main.
Ces deux classes se lancent depuis l'IDE (clic droit sur la classe > Run) : d'abord `Serveur`, puis `ClientConsole`.

## Structure

| Dossier | Contenu |
|---|---|
| `src/main/java/modele/` | Classes métier |
| `src/main/java/serveur/` | Serveur de sockets, accès à la base (`bdd`, `dao`), services (`service`) |
| `src/main/resources/` | Scripts SQL et modèle de configuration |
| `doc/` | Cahier des charges, diagramme de classes (`uml/`), MCD et MLD (`bdd/`) |
