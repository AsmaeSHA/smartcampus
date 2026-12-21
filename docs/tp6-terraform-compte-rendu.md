# TP 6 — Compte rendu : SmartCampus provisionné avec Terraform

## Architecture réalisée

```
infra/terraform/            (module racine)
├── versions.tf             provider kreuzwerker/docker ~> 4.2.0, Terraform >= 1.10
├── variables.tf            environment = "dev", naming = "smartcampus"
├── main.tf                 locals.prefix, image nginx:alpine, 2 appels du module web
├── outputs.tf              front_name, demo_name
└── modules/web/            (module enfant)
    ├── versions.tf / variables.tf / main.tf / outputs.tf
```

| Appel du module | Conteneur | URL |
|---|---|---|
| `module.front` | `smartcampus-dev-front` | http://localhost:8081 |
| `module.demo`  | `smartcampus-dev-demo`  | http://localhost:8082 (puis 8083 après l’étape 6.1) |

## Étape 3 — Pourquoi passer le nom et le port en entrée du module ?

Parce que le module ne contient alors aucune valeur propre à un usage précis : le même code
peut être appelé plusieurs fois (front, demo, ou un futur environnement) avec des noms et des ports
différents, sans dupliquer ni modifier le module.

## Étape 5 — Résultats obtenus

- `terraform plan -out=tfplan` : **Plan: 3 to add, 0 to change, 0 to destroy** (1 image + 2 conteneurs).
  Les identifiants Docker apparaissent en `(known after apply)`, ce qui est normal.
- `terraform output` : `demo_name = "smartcampus-dev-demo"`, `front_name = "smartcampus-dev-front"`.
- `terraform state list` :
  ```
  docker_image.nginx
  module.demo.docker_container.web
  module.front.docker_container.web
  ```

## Étape 6.1 — Changement de port (8082 → 8083)

- Ressource concernée : `module.demo.docker_container.web`.
- Le bloc `ports` d’un conteneur Docker ne peut pas être modifié sur place : le plan annonce un
  **remplacement** `-/+` (« forces replacement » sur `external`), soit
  **Plan: 1 to add, 0 to change, 1 to destroy**.
- `module.front` et `docker_image.nginx` restent inchangés.
- Après `apply`, `docker ps` montre un nouvel identifiant pour demo (port 8083) alors que front garde le sien.
  Un nouveau `terraform plan` affiche **No changes** : la configuration, l’état et
  l’infrastructure réelle concordent (idempotence).

## Étape 6.2 — `-var="environment=test"` (plan non appliqué)

- Nouveaux noms : `smartcampus-test-front` et `smartcampus-test-demo`.
- `environment` alimente `local.prefix`, lui‑même utilisé par les **deux** appels du module : une seule
  variable change donc le nom des deux conteneurs. Le nom force le remplacement, d’où
  **Plan: 2 to add, 0 to change, 2 to destroy** (l’image n’est pas touchée).
- Ce plan utilise le **même state** que `dev` : l’appliquer remplacerait les conteneurs dev au lieu
  de créer un environnement test à côté. Un environnement séparé exige un état séparé
  (autre dossier/backend `key`, ou workspace).

## Étape 6.3 — Nettoyage

`terraform plan -destroy` puis `terraform destroy` → **Destroy complete! Resources: 3 destroyed** (les deux conteneurs et l’image).
Les conteneurs sont supprimés avant l’image, dans l’ordre inverse des dépendances.
L’image `nginx:alpine` est retirée de l’état mais reste sur la machine grâce à `keep_locally = true`.
`terraform state list` ne renvoie plus rien. Les conteneurs d’autres projets visibles dans `docker ps -a`
ne sont pas touchés : ils ne figurent pas dans l’état de cette configuration.

## Étape 7 — Backend distant S3 (étude, non activé)

```hcl
terraform {
  backend "s3" {
    bucket       = "tp-devops-tfstate"
    key          = "smartcampus/dev/terraform.tfstate"
    region       = "eu-west-3"
    encrypt      = true
    use_lockfile = true
  }
}
```

**Deux `apply` simultanés sur le même état ?**
Avec `use_lockfile = true`, le premier `apply` crée l’objet `terraform.tfstate.tflock` et obtient
le verrou ; le second échoue immédiatement avec *Error acquiring the state lock* et ne modifie rien.
Il faut attendre la fin du premier, puis refaire un plan. Sans verrou, les deux exécutions
partiraient du même état ancien : la dernière écriture écraserait l’autre, ce qui peut produire un
état incohérent, des ressources en double ou des ressources « oubliées ».

**`.terraform.lock.hcl` vs `.tflock`**

| | `.terraform.lock.hcl` | `.tflock` |
|---|---|---|
| Rôle | Fige les versions et empreintes (hashes) des providers | Verrouille l’état pendant une opération |
| Créé par | `terraform init` | `plan`/`apply`/`destroy`, à côté du state dans S3 |
| Durée de vie | Permanent | Temporaire, supprimé à la fin de l’opération |
| Dans Git ? | **Oui** | **Non** (il n’existe que dans le backend) |

## Étape 8 — Versionnement

Règles ajoutées au `.gitignore` racine : `**/.terraform/`, `*.tfstate`, `*.tfstate.*`, `tfplan*`,
`*.tfplan`, `*.tfvars`, `*.tfvars.json`, `crash.log`.
À committer : les 8 fichiers `.tf`, `.terraform.lock.hcl` (généré par `terraform init`) et `.gitignore`.

Les captures d’exécution (plan, apply, outputs, state list, docker ps, pages Web, modification,
destruction) figurent dans le rapport PDF du TP.

## Bonus — Contrôle Terraform dans Jenkins

Deux stages ont été ajoutés au `Jenkinsfile` après le build du backend :

- **Terraform Init** : `terraform init -input=false` dans `infra/terraform` ;
- **Terraform Check** : `terraform fmt -check -recursive` puis `terraform validate`.

`plan` et `apply` ne sont pas exécutés par Jenkins : le provider est configuré pour Docker Desktop
sous Windows (`npipe`), alors que Jenkins tourne sous Linux (WSL). Les ajouter demanderait de changer
l’hôte Docker, de donner à l’utilisateur `jenkins` l’accès à Docker et d’ajouter une validation
humaine (`input`) avant `apply`.