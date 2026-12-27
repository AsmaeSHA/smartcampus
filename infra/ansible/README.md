# Ansible — déploiement de SmartCampus (TP 7)

Terraform (`terraform/`) crée deux serveurs vierges (conteneurs Ubuntu + SSH) et la base PostgreSQL.
Ansible (`ansible/site.yml`) les configure : le rôle `backend` installe l'API Spring Boot,
le rôle `frontend` installe Nginx et les pages React. Le mot de passe de la base est chiffré avec Vault.

| Serveur | Groupe Ansible | SSH | Application |
|---|---|---|---|
| api | backend | 2231 | http://localhost:8295 |
| front | frontend | 2232 | http://localhost:8290 |

## Lancer à la main (dans WSL)

```bash
# Avant : construire le .jar et les pages React
(cd backend && mvn -B clean package -DskipTests)
(cd frontend && npm ci && npm run build)

ssh-keygen -t ed25519 -f ~/.ssh/smartcampus_tp -N ""            # une seule fois
cp ~/.ssh/smartcampus_tp.pub infra/ansible/terraform/noeud/cle.pub

cd infra/ansible/terraform
terraform init && terraform apply
terraform output -raw inventaire > ../ansible/inventaire/hosts.ini

cd ../ansible
ansible all -m ping
ansible-playbook site.yml
```

Nettoyage : `cd infra/ansible/terraform && terraform destroy`.

## Dans Jenkins

- **App - Terraform Init / Fmt / Validate** : vérifient le code Terraform.
- **App - Ansible Check** : `--syntax-check` et `ansible-lint` sur le playbook.
- **App - Terraform Apply** (après confirmation) : crée les serveurs et écrit l'inventaire.
- **App - Ansible Deploy** : déploie SmartCampus. Résultat : http://localhost:8290

Non versionnés : le mot de passe Vault (`~/.smartcampus_vault_pass`) et `ansible/inventaire/hosts.ini` (généré par Terraform).
