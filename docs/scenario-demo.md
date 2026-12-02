# Scénario de démonstration SmartCampus

Durée visée : 10 à 15 minutes. Toutes les données viennent de `DevDataLoader` et `DemoDataLoader` (profil `dev`).

## Préparation (avant la démo)

Partir d'une base neuve pour avoir exactement les données ci-dessous :

```bash
cd backend
docker run --rm -v "%cd%":/app -v "%USERPROFILE%\.m2":/root/.m2 -w /app maven:3.9-eclipse-temurin-17 mvn clean package -DskipTests
cd ..
docker compose down -v
docker compose up --build -d
cd frontend
npm run dev
```

Ouvrir http://localhost:5173 dans deux fenêtres : une normale (étudiant), une en navigation privée (administrateur).

### Données disponibles au départ

| Type | Contenu |
|---|---|
| Espaces | Amphi A, Salle de cours 101, Salle de cours 102 (**en maintenance**), Salle TP informatique 1 (30 PC), Salle de réunion 1, Bibliothèque centrale, Terrain de sport, Buvette, avec leurs équipements |
| Réservations | 2 **en attente** qui se chevauchent sur la salle 101 (Etudiant Test, Sara), 1 **confirmée** (Amphi A, enseignant), 1 **refusée** (salle de réunion, Ahmed), 1 **annulée** (bibliothèque, Etudiant Test), 1 **terminée** (Amphi A, Sara) |
| Signalements | Projecteur en panne (**ouvert**), Salle non nettoyée (**en cours**), Prise défectueuse (**résolu**) |
| Annonces | Une pour tout le campus, une pour les étudiants, une pour les enseignants |
| Blocage | Terrain de sport, toute une journée dans 7 jours (tournoi) |

## Déroulé

### 1. Connexion étudiant
- Fenêtre 1 : `test@usms.ac.ma` / `test1234`.
- **À montrer :** l'accueil étudiant, les annonces « Bienvenue » et « Calendrier des examens » (pas celle des enseignants), la cloche.

### 2. Consultation des espaces et disponibilités
- Menu **Espaces** : les 8 espaces, filtre par type (ex. « Salle de cours »).
- La Salle de cours 102 apparaît **en maintenance** : impossible de la réserver (R3).
- Ouvrir la fiche **Amphi A** puis les disponibilités du jour de la réservation confirmée :
  le créneau est affiché « Occupé », sans nom ni justification (R12).
- Ouvrir la fiche **Terrain de sport** : la journée bloquée affiche le motif du tournoi.
- **Recherche avancée** : équipement « PC », quantité 20 → seule la Salle TP informatique 1 ;
  puis un créneau libre → les espaces occupés ou bloqués disparaissent.

### 3. Demande de réservation
- Dans la fiche **Salle de réunion 1**, cliquer sur **Réserver** : choisir un jour de la semaine prochaine, 10h-12h, avec une justification.
- **À montrer :** le message « Demande envoyée, en attente de validation ».
- Montrer une règle refusée, par exemple un dimanche ou un créneau à 21h (R4).
- Menu **Mes réservations** : la nouvelle demande (en attente), la réservation annulée, avec leurs statuts.

### 4. Connexion administrateur
- Fenêtre 2 : `admin@ensakh.ma` / `admin1234`.
- **À montrer :** la cloche affiche « Nouvelle demande de réservation : Salle de réunion 1 ... » (notification automatique).

### 5. Validation et refus automatique (R9)
- Page des réservations en attente : valider la demande d'**Etudiant Test** sur la **Salle de cours 101**.
- **À montrer :** la demande de **Sara** sur le même créneau passe automatiquement à « refusée » (motif « Créneau déjà confirmé »).
- Valider aussi la demande faite à l'étape 3.

### 6. Notification au demandeur
- Fenêtre 1 (étudiant) : actualiser.
- **À montrer :** la cloche affiche « Votre réservation de Salle de cours 101 du ... est confirmée ». Un clic la marque comme lue et le compteur baisse.

### 7. Signalement
- Étudiant : fiche **Bibliothèque centrale** → **Signaler un problème** (Sécurité, « Porte de secours bloquée »).
- Admin : la cloche affiche « Nouveau signalement : Bibliothèque centrale ».
- Admin, page **Signalements** : filtrer par statut, ouvrir le nouveau signalement, ajouter un commentaire, le passer **en cours**.
- Étudiant : notification « Votre signalement sur Bibliothèque centrale est en cours de traitement », et le suivi dans **Mes signalements**.

### 8. Annonce
- Admin, page **Annonces** : publier « Coupure d'électricité samedi » pour les **étudiants**.
- Étudiant : l'annonce apparaît sur l'accueil.
- Se connecter avec `enseignant@usms.ma` / `test1234` : l'annonce n'apparaît pas (public ciblé).

### 9. Blocage d'une salle (R11)
- Admin : fiche **Amphi A** → section **Blocages** → bloquer le jour de la réservation confirmée de l'enseignant.
- **À montrer :** l'aperçu liste la réservation qui sera annulée ; après confirmation elle passe à « annulée » avec le motif « salle bloquée », et l'enseignant est notifié.

### 10. Tableau de bord et export
- Admin, **Tableau de bord** : demandes en attente, réservations des 7 prochains jours, signalements ouverts, espaces en maintenance.
- **Statistiques** : choisir le mois en cours, montrer les réservations par salle et par statut, et le taux de refus.
- **Exporter en CSV** et ouvrir le fichier dans Excel (accents et colonnes corrects).

## Répétition et bugs

- Faire une répétition complète avec toute l'équipe sur une base neuve, avant la soutenance.
- Pour chaque problème trouvé : créer un ticket **Bug** dans Jira (étape, résultat attendu, résultat obtenu, capture), assigné au module concerné.
- La démo est prête quand le scénario se déroule du début à la fin sans erreur.

| Étape | OK | Remarque / ticket Bug |
|---|---|---|
| 1. Connexion étudiant | | |
| 2. Espaces, disponibilités et recherche | | |
| 3. Demande de réservation | | |
| 4. Connexion administrateur | | |
| 5. Validation et refus automatique | | |
| 6. Notification au demandeur | | |
| 7. Signalement | | |
| 8. Annonce | | |
| 9. Blocage | | |
| 10. Tableau de bord et export | | |