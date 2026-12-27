# Ansible — configuration des serveurs SmartCampus (TP 7)

Terraform (`noeuds/`) crée deux serveurs vierges, web1 et web2 (conteneurs Ubuntu + SSH).
Ansible (`site.yml`, rôle `nginx`) les configure : Nginx, page d'accueil, configuration, secret chiffré avec Vault.

| Serveur | SSH | HTTP |
|---|---|---|
| web1 | 2221 | http://localhost:8091 |
| web2 | 2222 | http://localhost:8092 |

Les ports HTTP sont 8091/8092 pour ne pas gêner `infra/terraform` (8081, 8083, 8090, 8095).

## Lancer à la main (dans WSL)

```bash
ssh-keygen -t ed25519 -f ~/.ssh/smartcampus_tp -N ""        # une seule fois
cp ~/.ssh/smartcampus_tp.pub noeuds/noeud/cle.pub              # si la clé a changé

cd infra/ansible/noeuds
terraform init && terraform apply
mkdir -p ../inventaire && terraform output -raw inventaire > ../inventaire/hosts.ini

cd ..
ansible all -m ping
ansible-playbook site.yml --ask-vault-pass
```

Nettoyage : `cd noeuds && terraform destroy`.

## Dans Jenkins

Le stage **Ansible Check** du `Jenkinsfile` vérifie le playbook (`--syntax-check` et `ansible-lint`) à chaque build,
comme le stage Terraform Check le fait pour `infra/terraform`. Il ne crée ni ne modifie aucun serveur.

Non versionnés : `.vault_pass` (mot de passe Vault) et `inventaire/hosts.ini` (généré par Terraform).
