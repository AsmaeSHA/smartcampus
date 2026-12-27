pipeline {
    agent any

    tools {
        jdk 'JDK17'
        maven 'Maven'
    }

    environment {
        TF_DIR         = 'infra/tp7-ansible/terraform'
        ANSIBLE_DIR    = 'infra/tp7-ansible/ansible'
        TF_STATE       = "${JENKINS_HOME}/tfstate/smartcampus-tp7.tfstate"
        TF_IN_AUTOMATION = 'true'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build') {
            steps {
                dir('backend') {
                    sh 'mvn -B clean package -DskipTests'
                }
            }
        }

        stage('Test') {
            steps {
                dir('backend') {
                    sh 'mvn -B test'
                }
            }
        }

        stage('Archive Artifact') {
            steps {
                archiveArtifacts artifacts: 'backend/target/*.jar', fingerprint: true
            }
        }

        stage('Build Frontend') {
            steps {
                sh 'docker run --rm --user $(id -u):$(id -g) -e HOME=/tmp -v "$WORKSPACE/frontend":/app -w /app node:20-alpine sh -c "npm ci && npm run build"'
            }
        }

        stage('Terraform Init') {
            steps {
                dir("${TF_DIR}") {
                    sh 'terraform init -input=false'
                }
            }
        }

        stage('Terraform Fmt') {
            steps {
                dir("${TF_DIR}") {
                    sh 'terraform fmt -check -recursive -diff'
                }
            }
        }

        stage('Terraform Validate') {
            steps {
                dir("${TF_DIR}") {
                    sh 'terraform validate'
                }
            }
        }

        stage('Ansible Check') {
            steps {
                withCredentials([file(credentialsId: 'vault-pass', variable: 'ANSIBLE_VAULT_PASSWORD_FILE')]) {
                    dir("${ANSIBLE_DIR}") {
                        sh 'ANSIBLE_CONFIG=$PWD/ansible.cfg ansible-playbook site.yml --syntax-check'
                        sh 'ANSIBLE_CONFIG=$PWD/ansible.cfg ansible-lint site.yml'
                    }
                }
            }
        }

        stage('Terraform Apply') {
            input {
                message 'Appliquer le déploiement ?'
            }
            steps {
                withCredentials([
                    sshUserPrivateKey(credentialsId: 'smartcampus-ssh', keyFileVariable: 'SSH_KEY'),
                    file(credentialsId: 'vault-pass', variable: 'ANSIBLE_VAULT_PASSWORD_FILE')
                ]) {
                    // La cle publique est deduite de la cle privee stockee dans Jenkins
                    sh 'ssh-keygen -y -f "$SSH_KEY" > "$TF_DIR/noeud/cle.pub"'
                    // Le mot de passe de la base vient du Vault : une seule source
                    sh '''
                        set +x
                        export TF_VAR_db_password="$(ansible-vault view "$ANSIBLE_DIR/group_vars/all/vault.yml" | sed -n 's/^vault_db_password: *//p')"
                        test -n "$TF_VAR_db_password"
                        mkdir -p "$(dirname "$TF_STATE")"
                        cd "$TF_DIR"
                        terraform apply -input=false -auto-approve -state="$TF_STATE"
                        terraform output -state="$TF_STATE" -raw inventaire > "../ansible/inventaire/hosts.ini"
                    '''
                }
            }
        }

        stage('Ansible Deploy') {
            steps {
                withCredentials([
                    sshUserPrivateKey(credentialsId: 'smartcampus-ssh', keyFileVariable: 'ANSIBLE_PRIVATE_KEY_FILE'),
                    file(credentialsId: 'vault-pass', variable: 'ANSIBLE_VAULT_PASSWORD_FILE')
                ]) {
                    dir("${ANSIBLE_DIR}") {
                        sh 'ANSIBLE_CONFIG=$PWD/ansible.cfg ansible-playbook site.yml'
                    }
                }
            }
        }
    }

    post {
        success {
            echo 'SmartCampus : http://localhost:8290'
        }
        failure {
            echo 'Échec : lire le journal du stage en erreur'
        }
    }
}
