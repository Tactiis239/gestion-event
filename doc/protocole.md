# Protocole client / serveur

Ce document fixe les échanges entre le client JavaFX et le serveur (issue #12).
Chaque fonctionnalité du [cahier des charges](cahier-des-charges.md) correspond à une commande.

---

## 1. Règles générales

- Le client se connecte au serveur par socket TCP, port **5001**.
- Tout le texte est encodé en **UTF-8**.
- **Une requête = une ligne**, **une réponse = une ligne**. Le serveur répond toujours, dans l'ordre des requêtes.
- Le serveur n'envoie jamais rien de lui-même : pour voir les nouveautés (invitation reçue, nouveau message…), le client redemande la liste.

### Format d'une requête

```
COMMANDE;champ1;champ2;...
```

Les champs sont séparés par `;`.

### Format d'une réponse

```
OK
OK|élément
OK|élément1|élément2|...
ERREUR|message à afficher à l'utilisateur
```

- La réponse commence par `OK` ou `ERREUR`.
- Les éléments sont séparés par `|`. Une liste vide donne simplement `OK`.
- Les champs d'un élément sont séparés par `;`.

### Format des valeurs

| Type | Format | Exemple |
|---|---|---|
| Date et heure | ISO, sans secondes | `2027-07-21T19:00` |
| Nombre décimal | Point décimal | `2.5` |
| Booléen | `true` ou `false` | `true` |
| Type d'événement | `ANNIVERSAIRE`, `MARIAGE`, `SOIREE`, `AUTRE` | |
| Type de besoin | `CONSOMMABLE`, `MATERIEL_SON`, `MATERIEL_LUMIERE` | |
| État d'un matériel | `NEUF`, `BON`, `USE`, `HORS_SERVICE` | |
| Champ facultatif non rempli | Champ vide | `...;Valenciennes;;...` |

### Caractères interdits

Les caractères `;` et `|` et le retour à la ligne servent au découpage : ils sont **interdits dans les textes saisis** (nom, lieu, description, message…).
Le client refuse la saisie avant d'envoyer ; le serveur répond `ERREUR|Requête mal formée` s'il en reçoit quand même.

### Connexion et droits

- Tant que `CONNEXION` n'a pas réussi, toute autre commande reçoit `ERREUR|Non connecté`.
- Le serveur retient la personne connectée sur la socket : **le client n'envoie jamais son propre identifiant**, on ne peut donc pas agir à la place de quelqu'un d'autre.
- Les droits sont vérifiés par le serveur (règles de gestion du cahier des charges). Une action interdite reçoit `ERREUR|Accès refusé : ...`.
- Fermer la socket déconnecte le client.

---

## 2. Commandes

### Connexion

| Action | Requête | Réponse |
|---|---|---|
| Se connecter | `CONNEXION;email;mdp` | `OK\|idPersonne;prenom;nom` |

### Événements

| Action | Qui | Requête | Réponse |
|---|---|---|---|
| Lister mes événements | Connecté | `LISTER_EVENEMENTS` | `OK\|idEvenement;nom;type;date;lieu;role\|...` |
| Créer un événement | Connecté | `CREER_EVENEMENT;nom;type;date;lieu;prix;description` | `OK\|idEvenement` |
| Voir un événement | Organisateur ou invité | `DETAIL_EVENEMENT;idEvenement` | `OK\|idEvenement;nom;type;date;lieu;prix;description;role` |
| Modifier un événement | Organisateur | `MODIFIER_EVENEMENT;idEvenement;nom;type;date;lieu;prix;description` | `OK` |

`role` indique la place de la personne connectée dans l'événement :
`ORGANISATEUR`, ou le statut de son invitation (`EN_ATTENTE`, `ACCEPTEE`, `REFUSEE`).

`LISTER_EVENEMENTS` renvoie les événements organisés **et** ceux où l'on est invité, du plus proche au plus lointain.
Les événements dont le rôle est `EN_ATTENTE` sont les invitations à afficher dans les notifications.

### Invitations et organisateurs

| Action | Qui | Requête | Réponse |
|---|---|---|---|
| Inviter une personne | Organisateur | `INVITER;idEvenement;email` | `OK` |
| Répondre à son invitation | Invité | `REPONDRE_INVITATION;idEvenement;reponse` | `OK` |
| Lister les invités | Participant | `LISTER_INVITES;idEvenement` | `OK\|idPersonne;prenom;nom;statut\|...` |
| Ajouter un co-organisateur | Organisateur | `AJOUTER_ORGANISATEUR;idEvenement;email` | `OK` |
| Lister les organisateurs | Participant | `LISTER_ORGANISATEURS;idEvenement` | `OK\|idPersonne;prenom;nom\|...` |

`reponse` vaut `ACCEPTER` ou `REFUSER`.

### Besoins et budget

| Action | Qui | Requête | Réponse |
|---|---|---|---|
| Lister les besoins | Participant | `LISTER_BESOINS;idEvenement` | `OK\|besoin\|besoin\|...` (voir ci-dessous) |
| Ajouter un besoin | Organisateur | `AJOUTER_BESOIN;idEvenement;...` (voir ci-dessous) | `OK\|idBesoin` |
| Supprimer un besoin | Organisateur | `SUPPRIMER_BESOIN;idEvenement;idBesoin` | `OK` |
| Prendre en charge un besoin | Participant | `PRENDRE_BESOIN;idEvenement;idBesoin` | `OK` |
| Attribuer un besoin | Organisateur | `ATTRIBUER_BESOIN;idEvenement;idBesoin;idPersonne` | `OK` |
| Afficher le budget | Participant | `BUDGET;idEvenement` | `OK\|budget` |

**Ajouter un besoin** — les derniers champs dépendent du type :

```
AJOUTER_BESOIN;idEvenement;CONSOMMABLE;nom;prix;quantite;perissable
AJOUTER_BESOIN;idEvenement;MATERIEL_SON;nom;prix;quantite;aRendre;etat;decibels;puissanceWatts
AJOUTER_BESOIN;idEvenement;MATERIEL_LUMIERE;nom;prix;quantite;aRendre;etat;lumens;couleur
```

**Un besoin dans la réponse de `LISTER_BESOINS`** — huit champs communs, puis les champs du type dans le même ordre que ci-dessus :

```
idBesoin;type;nom;prix;quantite;cout;idAcheteur;nomAcheteur;...champs du type
```

- `cout` = prix × quantité, calculé par le serveur.
- `idAcheteur` et `nomAcheteur` sont vides tant que personne n'a pris le besoin en charge.
- `ATTRIBUER_BESOIN` : la personne désignée doit être un participant de l'événement.

### Messages

| Action | Qui | Requête | Réponse |
|---|---|---|---|
| Lire les messages | Participant | `LISTER_MESSAGES;idEvenement` | `OK\|idMessage;date;nomEnvoyeur;contenu\|...` |
| Envoyer un message | Participant | `ENVOYER_MESSAGE;idEvenement;contenu` | `OK\|idMessage` |

Les messages sont renvoyés du plus ancien au plus récent. `nomEnvoyeur` est le prénom suivi du nom.

---

## 3. Erreurs

| Réponse | Quand |
|---|---|
| `ERREUR\|Non connecté` | Commande envoyée avant une connexion réussie |
| `ERREUR\|Commande inconnue` | Le premier champ n'est pas une commande de ce document |
| `ERREUR\|Requête mal formée` | Mauvais nombre de champs, nombre ou date illisible, caractère interdit |
| `ERREUR\|Accès refusé : ...` | Mauvais identifiants, ou droit manquant (`AccesRefuseException`) |
| `ERREUR\|Événement introuvable` | L'identifiant ne correspond à aucun événement, ou la personne n'y est ni organisatrice ni invitée |
| `ERREUR\|...` | Autre refus du modèle, par exemple `Cette personne est déjà invitée` |

Le client affiche tel quel le texte placé après `ERREUR|`.

---

## 4. Exemple : le scénario de démonstration

`>` : envoyé par le client, `<` : répondu par le serveur.

**Client d'Alice**

```
> CONNEXION;alice@example.org;motdepasse
< OK|1;Alice;Martin
> CREER_EVENEMENT;Soirée jeux;SOIREE;2027-01-15T20:00;Valenciennes;0;On apporte ses jeux
< OK|2
> INVITER;2;bob@example.org
< OK
```

**Client de Bob**

```
> CONNEXION;bob@example.org;motdepasse
< OK|2;Bob;Durand
> LISTER_EVENEMENTS
< OK|2;Soirée jeux;SOIREE;2027-01-15T20:00;Valenciennes;EN_ATTENTE
> REPONDRE_INVITATION;2;ACCEPTER
< OK
```

**Client d'Alice**

```
> AJOUTER_BESOIN;2;CONSOMMABLE;Jus de fruits;2;6;true
< OK|4
> AJOUTER_BESOIN;2;MATERIEL_SON;Enceinte;30;1;true;BON;90;100
< OK|5
```

**Client de Bob**

```
> PRENDRE_BESOIN;2;5
< OK
> ENVOYER_MESSAGE;2;Je ramène l'enceinte !
< OK|2
```

**Client d'Alice**

```
> LISTER_BESOINS;2
< OK|4;CONSOMMABLE;Jus de fruits;2.0;6;12.0;;;true|5;MATERIEL_SON;Enceinte;30.0;1;30.0;2;Bob Durand;true;BON;90;100
> BUDGET;2
< OK|42.0
> LISTER_MESSAGES;2
< OK|2;2026-12-01T18:30;Bob Durand;Je ramène l'enceinte !
```

**Client de Bob** (il n'est pas organisateur)

```
> INVITER;2;chloe@example.org
< ERREUR|Accès refusé : seul un organisateur peut inviter
```

---

## 5. Conseils pour le code Java

- Découper une requête : `ligne.split(";", -1)`. Le `-1` garde les champs vides en fin de ligne.
- Découper une réponse : `ligne.split("\\|", -1)`, puis `split(";", -1)` sur chaque élément. Le `|` doit être échappé car `split` attend une expression régulière.
- Côté serveur, un `switch` sur le premier champ dans `GestionClient` appelle le bon service ; un `try / catch` autour transforme les exceptions en réponse `ERREUR|...`.
- Les noms de commandes peuvent être rangés dans une `enum` utilisée par le client et par le serveur, pour éviter les fautes de frappe.

---

## 6. Limites assumées

- Le mot de passe circule en clair sur la socket : acceptable pour ce projet, à chiffrer dans une vraie application.
- La bannière d'un événement n'est pas transmise (une image ne tient pas dans une ligne de texte).
- Pas de création de compte ni de suppression d'événement : hors périmètre du cahier des charges.
