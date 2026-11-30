# Tests manuels du serveur

Commandes à recopier dans `client.ClientConsole` pour vérifier le serveur à la main.
Le détail de chaque commande est dans le [protocole](protocole.md).

## Préparation

1. Pour repartir d'une base neuve (et retrouver les mêmes numéros qu'ici) : arrêter le serveur et supprimer le fichier `evenements.db` à la racine du projet.
2. Lancer `serveur.Serveur` : il affiche `Serveur démarré sur le port 5001`.
3. Lancer `client.ClientConsole` **deux fois** : une console pour Alice, une pour Bob.
   Dans IntelliJ, cocher *Allow multiple instances* dans la configuration de lancement.

Tous les comptes de test ont le mot de passe `motdepasse` :
`alice@example.org`, `bob@example.org`, `chloe@example.org`, `david@example.org`.

> Les numéros `2`, `4` et `5` ci-dessous sont les identifiants donnés par une base neuve.
> Sur une base déjà utilisée, lire le numéro dans la réponse (`OK|2`) et l'utiliser dans les commandes suivantes.

---

## 1. Scénario de démonstration

Taper une ligne à la fois et comparer avec la réponse attendue.

### Console d'Alice : elle crée une soirée et invite Bob

| Requête | Réponse attendue |
|---|---|
| `CONNEXION;alice@example.org;motdepasse` | `OK\|1;Alice;Martin` |
| `LISTER_EVENEMENTS` | `OK\|1;Les 23 ans de Chloé;ANNIVERSAIRE;2027-07-21T19:00;Valenciennes;EN_ATTENTE` |
| `CREER_EVENEMENT;Soirée jeux;SOIREE;2027-01-15T20:00;Valenciennes;0;On apporte ses jeux` | `OK\|2` |
| `INVITER;2;bob@example.org` | `OK` |

### Console de Bob : il voit l'invitation et l'accepte

| Requête | Réponse attendue |
|---|---|
| `CONNEXION;bob@example.org;motdepasse` | `OK\|2;Bob;Durand` |
| `LISTER_EVENEMENTS` | `OK\|2;Soirée jeux;SOIREE;2027-01-15T20:00;Valenciennes;EN_ATTENTE` |
| `REPONDRE_INVITATION;2;ACCEPTER` | `OK` |

### Console d'Alice : elle ajoute deux besoins

| Requête | Réponse attendue |
|---|---|
| `AJOUTER_BESOIN;2;CONSOMMABLE;Jus de fruits;2;6;true` | `OK\|4` |
| `AJOUTER_BESOIN;2;MATERIEL_SON;Enceinte;30;1;true;BON;90;100` | `OK\|5` |

### Console de Bob : il prend l'enceinte et écrit un message

| Requête | Réponse attendue |
|---|---|
| `PRENDRE_BESOIN;2;5` | `OK` |
| `ENVOYER_MESSAGE;2;Je ramène l'enceinte !` | `OK\|2` |

### Console d'Alice : elle vérifie

| Requête | Réponse attendue |
|---|---|
| `LISTER_BESOINS;2` | Le jus sans acheteur, l'enceinte avec `2;Bob Durand` |
| `BUDGET;2` | `OK\|42.0` |
| `LISTER_MESSAGES;2` | `OK\|2;(date);Bob Durand;Je ramène l'enceinte !` |

### Console de Bob : il tente une action interdite

| Requête | Réponse attendue |
|---|---|
| `INVITER;2;chloe@example.org` | `ERREUR\|Accès refusé : seul un organisateur peut inviter` |

---

## 2. Autres commandes

À la suite du scénario, dans la console d'Alice.

| Requête | Réponse attendue |
|---|---|
| `DETAIL_EVENEMENT;2` | `OK\|2;Soirée jeux;SOIREE;2027-01-15T20:00;Valenciennes;0.0;On apporte ses jeux;ORGANISATEUR` |
| `LISTER_INVITES;2` | `OK\|2;Bob;Durand;ACCEPTEE` |
| `MODIFIER_EVENEMENT;2;Soirée jeux de société;SOIREE;2027-01-16T20:00;Lille;5;` | `OK` |
| `AJOUTER_ORGANISATEUR;2;chloe@example.org` | `OK` |
| `LISTER_ORGANISATEURS;2` | `OK\|1;Alice;Martin\|3;Chloé;Petit` |
| `ATTRIBUER_BESOIN;2;4;2` | `OK` (le jus est attribué à Bob) |
| `AJOUTER_BESOIN;2;MATERIEL_LUMIERE;Spot;10;2;false;NEUF;500;rouge` | `OK\|6` |
| `SUPPRIMER_BESOIN;2;6` | `OK` |
| `BUDGET;2` | `OK\|42.0` |

---

## 3. Erreurs

| Console | Requête | Réponse attendue |
|---|---|---|
| Nouvelle console, avant connexion | `LISTER_EVENEMENTS` | `ERREUR\|Non connecté` |
| Nouvelle console | `CONNEXION;alice@example.org;mauvais` | `ERREUR\|Accès refusé : email ou mot de passe incorrect` |
| Alice | `INVITER;2;bob@example.org` | `ERREUR\|Cette personne est déjà invitée` |
| Alice | `INVITER;2;inconnu@example.org` | `ERREUR\|Aucun compte avec cet e-mail` |
| Alice | `ATTRIBUER_BESOIN;2;4;4` | `ERREUR\|Un besoin ne peut être attribué qu'à un participant` |
| Alice | `AJOUTER_ORGANISATEUR;2;chloe@example.org` | `ERREUR\|Cette personne est déjà organisatrice` |
| Bob | `AJOUTER_BESOIN;2;CONSOMMABLE;Chips;1;3;false` | `ERREUR\|Accès refusé : seul un organisateur peut ajouter un besoin` |
| Bob | `DETAIL_EVENEMENT;1` | `ERREUR\|Événement introuvable` (Bob n'y est pas invité) |
| Bob | `DETAIL_EVENEMENT;999` | `ERREUR\|Événement introuvable` |
| Bob | `BUDGET;abc` | `ERREUR\|Requête mal formée` |
| Bob | `BUDGET` | `ERREUR\|Requête mal formée` |
| Bob | `DANSER` | `ERREUR\|Commande inconnue` |

### Un invité qui n'a pas accepté ne voit pas le contenu

Alice est invitée à l'anniversaire de Chloé (événement 1) mais n'a pas encore répondu.

| Console | Requête | Réponse attendue |
|---|---|---|
| Alice | `DETAIL_EVENEMENT;1` | `OK\|1;Les 23 ans de Chloé;...;EN_ATTENTE` |
| Alice | `LISTER_BESOINS;1` | `ERREUR\|Accès refusé : réservé aux participants de l'événement` |
| Alice | `REPONDRE_INVITATION;1;ACCEPTER` | `OK` |
| Alice | `BUDGET;1` | `OK\|54.0` |
