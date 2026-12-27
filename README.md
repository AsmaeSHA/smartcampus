# SmartCampus

Plateforme de services du campus de l'ENSA Khouribga : consultation et réservation des salles,
signalement des problèmes, annonces et notifications. Projet GI3 TALIS (ENSA Khouribga).

- Cahier des charges (v3.9) : [docs/cahier-des-charges.pdf](docs/cahier-des-charges.pdf)
- Méthode : Scrum en 4 sprints, suivi des tickets dans Jira (clé `SC`).

## Fonctionnalités par module

### A. Comptes et connexion
- Connexion avec l'e-mail institutionnel : `@usms.ac.ma` (étudiant), `@usms.ma` (enseignant),
  `@ensakh.ma` (administrateur).
- L'administrateur crée, modifie, active ou désactive les comptes, un par un ou par import CSV.
- Changement de mot de passe, obligatoire à la première connexion d'un compte créé par l'administrateur.
- Les droits sont toujours vérifiés côté serveur (R13).

### B. Espaces
- Tout utilisateur connecté consulte la liste des espaces, les filtre par type et ouvre la fiche d'un espace.
- L'administrateur crée, modifie et archive un espace (l'archivage ne supprime rien).
- Mise en maintenance et remise en service : seul un espace actif est réservable (R3).
- Blocage d'un espace sur une période : les réservations confirmées de la période sont annulées
  avec le motif « salle bloquée » (R11).
- Chaque espace a ses équipements avec leur quantité (ex. « PC × 30 », « Vidéoprojecteur × 1 »), gérés par l'administrateur.
- Recherche avancée : par type, par équipement avec une quantité minimale, et par créneau libre
  (sans réservation confirmée ni blocage). Seuls les espaces actifs sont proposés.

### C. Réservations
- Un étudiant ou un enseignant demande un créneau avec une justification (R6), de 8h à 20h,
  du lundi au samedi (R4), au moins 8 heures avant et au plus 30 jours à l'avance (R5).
- Toutes les demandes passent par l'administrateur, qui les valide ou les refuse (R7, R8).
  Une validation refuse automatiquement les demandes en attente sur le même créneau (R9).
- Annulation par le demandeur jusqu'à 24 heures avant le début (R10), ou par l'administrateur avec un motif.
- Disponibilités d'un espace : les autres utilisateurs voient seulement « Occupé » (R12).
- Historique de ses réservations, avec le statut et le motif de refus ou d'annulation.

### D. Signalements
- Un étudiant ou un enseignant signale un problème dans une salle (matériel, propreté, sécurité, autre).
- L'administrateur filtre les signalements, les commente et les fait passer
  de OUVERT à EN_COURS, RESOLU puis FERME.

### E. Annonces
- L'administrateur publie, modifie et retire des annonces pour tout le campus, les étudiants ou les enseignants.
- Les annonces actives s'affichent sur l'accueil des personnes concernées.

### F. Notifications
- Une cloche avec le nombre de notifications non lues, dans la barre de navigation.
- L'administrateur est prévenu de chaque nouvelle demande et de chaque nouveau signalement.
- Le demandeur est prévenu quand sa demande est confirmée, refusée ou annulée par l'administration,
  et quand son signalement passe à EN_COURS ou RESOLU.
- Les notifications lues sont supprimées au bout de 30 jours (R14), chaque nuit à 3h.

### G. Tableau de bord
- Vue d'ensemble pour l'administrateur, statistiques des réservations et export CSV.

## Structure du dépôt

| Dossier ou fichier | Contenu |
|---|---|
| `backend/` | API Spring Boot 3 (Java 17, Maven), un package par module |
| `frontend/` | Interface React (Vite) |
| `compose.yaml` | Base PostgreSQL 16 et API, avec Docker Compose |
| `k8s/` | Fichiers de déploiement Kubernetes |
| `docs/` | Cahier des charges |
| `Jenkinsfile` | Pipeline d'intégration continue |

## Lancer le projet

### Prérequis
- [Docker Desktop](https://www.docker.com/products/docker-desktop/) démarré
- [Node.js](https://nodejs.org) 18 ou plus récent
- Java et Maven ne sont pas nécessaires : le backend est compilé dans un conteneur Maven.

### 1. Compiler le backend
Depuis le dossier `backend` :

```bash
# Windows (cmd)
docker run --rm -v "%cd%":/app -v "%USERPROFILE%\.m2":/root/.m2 -w /app maven:3.9-eclipse-temurin-17 mvn clean package -DskipTests

# macOS / Linux
docker run --rm -v "$PWD":/app -v "$HOME/.m2":/root/.m2 -w /app maven:3.9-eclipse-temurin-17 mvn clean package -DskipTests
```

Le fichier `backend/target/smartcampus-0.1.0.jar` doit être créé. À refaire après chaque modification du backend.

### 2. Démarrer la base et l'API
Depuis la racine du dépôt :

```bash
docker compose up --build -d
```

- API : http://localhost:8095 (contrôle : http://localhost:8095/actuator/health)
- PostgreSQL : `localhost:5433` (base, utilisateur et mot de passe : `smartcampus`)
- Le profil `dev` est actif : les comptes et les données de test sont créés au premier démarrage.

Commandes utiles :

| Action | Commande |
|---|---|
| Voir l'état des conteneurs | `docker compose ps` |
| Voir les journaux de l'API | `docker compose logs -f api` |
| Arrêter | `docker compose down` |
| Repartir d'une base neuve | `docker compose down -v` puis `docker compose up --build -d` |

### 3. Démarrer le frontend
Depuis le dossier `frontend` :

```bash
npm install
npm run dev
```

Ouvrir http://localhost:5173. Les appels `/api` sont redirigés vers http://localhost:8081
(backend lancé avec Maven). Avec l'API de Docker Compose, définir le port 8095 avant `npm run dev` :
`VITE_API_PROXY_TARGET=http://localhost:8095 npm run dev`
(PowerShell : `$env:VITE_API_PROXY_TARGET="http://localhost:8095"; npm run dev`).

### 4. Lancer les tests du backend
Depuis le dossier `backend`, avec la même commande Docker qu'à l'étape 1 en remplaçant
`mvn clean package -DskipTests` par `mvn test`. Les tests utilisent une base H2 en mémoire.

## Comptes de test (profil dev, données fictives)
Créés automatiquement au démarrage par `DevDataLoader`.

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Administrateur | admin@ensakh.ma | admin1234 |
| Étudiant | test@usms.ac.ma | test1234 |
| Étudiant | sara.etudiant@usms.ac.ma | test1234 |
| Étudiant | ahmed.etudiant@usms.ac.ma | test1234 |
| Enseignant | enseignant@usms.ma | test1234 |
| Enseignant | nadia.enseignant@usms.ma | test1234 |

Espaces créés : au moins un de chaque type (amphithéâtre, salle de cours, salle de réunion,
bibliothèque, terrain, buvette), avec leurs équipements.

## Intégration continue (Jenkins)
Le `Jenkinsfile` exécute, à chaque build :

1. **Checkout** : récupération du dépôt.
2. **Build** : `mvn -B clean package -DskipTests` dans `backend`.
3. **Test** : `mvn -B test` (tests JUnit 5, Mockito, H2).
4. **Archive Artifact** : archivage du `.jar` produit.

Une Pull Request n'est mergée que si le build et les tests passent.

## Déploiement Kubernetes (Minikube)
Le dossier `k8s/` déploie l'API (3 réplicas) et PostgreSQL sur un cluster local Minikube.

| Fichier | Rôle |
|---|---|
| `configmap.yaml` | Configuration de l'API (port 8081, URL de la base, profil `dev`) |
| `secret.yaml` | Mot de passe de la base |
| `postgres.yaml` | Base PostgreSQL 16 avec un volume persistant (1 Gi) et son service |
| `deployment.yaml` | API Spring Boot, 3 réplicas, sondes de santé sur `/actuator/health` |
| `service.yaml` | Service interne de l'API (port 80 vers 8081) |

```bash
# 1. Démarrer Minikube et construire l'image dans son Docker
#    (le jar doit d'abord être compilé, voir « Compiler le backend »)
minikube start
minikube image build -t smartcampus:1.0 backend

# 2. Déployer
kubectl apply -f k8s/

# 3. Vérifier et accéder à l'API
kubectl get pods
kubectl port-forward service/smartcampus 8090:80
```

## Organisation du travail
Le projet est mené en Scrum : le backlog, les sprints et les tickets sont suivis dans Jira.

- Une branche par ticket : `feature/SC-xx-nom-court` (ou `bugfix/SC-xx-...`).
- Chaque message de commit commence par la clé Jira : `SC-xx Ajoute ...`.
- Une Pull Request par ticket, relue par le relecteur indiqué avant le merge.