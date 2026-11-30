# SmartCampus


Titre : SmartCampus, plateforme de services du campus

## Fonctionnalités (Sprint 1)
- Connexion des étudiants avec e-mail institutionnel et mot de passe (SC-4)
- Création d'espaces par un administrateur (SC-16) via `POST /api/espaces`. Le code est unique et
  l'espace est créé automatiquement avec le statut `ACTIVE`.

## Gestion des espaces (Sprint 2)
- Modification d'un espace par un administrateur (SC-17) via `PUT /api/espaces/{id}`.
- Archivage logique d'un espace (SC-18) via `PATCH /api/espaces/{id}/archiver`, sans suppression des données.
- Mise en maintenance et remise en service (SC-19) via
  `PATCH /api/admin/espaces/{id}/statut`. Seul un espace `ACTIVE` est réservable.
- Création, consultation et levée de blocages de période (SC-25) via
  `/api/admin/espaces/{id}/blocages` et `/api/admin/blocages/{id}/lever`.
  Les réservations confirmées sont prévisualisées avant blocage, puis annulées
  avec le motif `salle bloquée` et une notification au demandeur. Les périodes
  qui se touchent sans se chevaucher sont autorisées; PostgreSQL protège aussi
  l'absence de chevauchement entre blocages actifs.
- Les étudiants et enseignants peuvent demander une réservation via
  `POST /api/reservations`. L'administrateur peut confirmer ou refuser une demande
  via `PATCH /api/admin/reservations/{id}/statut`. Une salle en maintenance ou
  une période bloquée est refusée côté serveur.
- Les périodes occupées et bloquées sont consultables via
  `GET /api/espaces/{id}/disponibilites?debut=...&fin=...`.

## Annonces
- Publication d'annonces par un administrateur via `POST /api/annonces`
  (également disponible sur `POST /api/admin/annonces`).
- Le public peut être tout le campus ou un rôle précis; l'annonce est datée et expire
  à la date choisie. La liste d'administration est disponible via `GET /api/admin/annonces`.
- Modification via `PUT /api/admin/annonces/{id}` et retrait logique via
  `POST /api/admin/annonces/{id}/retirer`. Les annonces actives sont affichées aux
  étudiants et enseignants concernés via `GET /api/annonces`.

## Structure
- `backend/` : API Spring Boot (Java 17, Maven)
- `frontend/` : interface React (Vite)
- `docs/` : cahier des charges et diagrammes
- `docker-compose.yml` : base PostgreSQL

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

Espaces créés : un de chaque type (amphithéâtre, salle de cours, salle de réunion, bibliothèque, terrain, buvette).

## Suivi du travail
Chaque branche, commit et Pull Request contient la clé Jira du ticket (ex. `SC-11`).

## CI/CD

Continuous integration is managed by Jenkins. 