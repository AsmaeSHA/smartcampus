pipeline {
    agent any

    tools {
        jdk 'JDK17'
        maven 'Maven'
    }

    environment {
        TF_DIR         = 'infra/terraform'
        ANSIBLE_DIR    = 'infra/ansible'
        APP_TF_DIR         = 'infra/tp7-ansible/terraform'
        APP_ANSIBLE_DIR    = 'infra/tp7-ansible/ansible'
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

        stage('Terraform Check') {
            steps {
                dir("${TF_DIR}") {
                    sh 'terraform fmt -check -recursive'
                    sh 'terraform validate'
                }
            }
        }

        stage('Ansible Check') {
            steps {
                dir("${ANSIBLE_DIR}") {
                    sh 'ansible-playbook site.yml --syntax-check'
                    sh 'ansible-lint site.yml'
                }
            }
        }

        stage('App - Terraform Init') {
            steps {
                dir("${APP_TF_DIR}") {
                    sh 'terraform init -input=false'
                }
            }
        }

        stage('App - Terraform Fmt') {
            steps {
                dir("${APP_TF_DIR}") {
                    sh 'terraform fmt -check -recursive -diff'
                }
            }
        }

        stage('App - Terraform Validate') {
            steps {
                dir("${APP_TF_DIR}") {
                    sh 'terraform validate'
                }
            }
        }

        stage('App - Ansible Check') {
            steps {
                withCredentials([file(credentialsId: 'vault-pass', variable: 'ANSIBLE_VAULT_PASSWORD_FILE')]) {
                    dir("${APP_ANSIBLE_DIR}") {
                        sh 'ANSIBLE_CONFIG=$PWD/ansible.cfg ansible-playbook site.yml --syntax-check'
                        sh 'ANSIBLE_CONFIG=$PWD/ansible.cfg ansible-lint site.yml'
                    }
                }
            }
        }

        stage('App - Terraform Apply') {
            input {
                message 'Appliquer le déploiement ?'
            }
            steps {
                withCredentials([
                    sshUserPrivateKey(credentialsId: 'smartcampus-ssh', keyFileVariable: 'SSH_KEY'),
                    file(credentialsId: 'vault-pass', variable: 'ANSIBLE_VAULT_PASSWORD_FILE')
                ]) {
                    // La cle publique est deduite de la cle privee stockee dans Jenkins
                    sh 'ssh-keygen -y -f "$SSH_KEY" > "$APP_TF_DIR/noeud/cle.pub"'
                    // Le mot de passe de la base vient du Vault : une seule source
                    sh '''
                        set +x
                        export TF_VAR_db_password="$(ansible-vault view "$APP_ANSIBLE_DIR/group_vars/all/vault.yml" | sed -n 's/^vault_db_password: *//p')"
                        test -n "$TF_VAR_db_password"
                        mkdir -p "$(dirname "$TF_STATE")"
                        cd "$APP_TF_DIR"
                        terraform apply -input=false -auto-approve -state="$TF_STATE"
                        terraform output -state="$TF_STATE" -raw inventaire > "../ansible/inventaire/hosts.ini"
                    '''
                }
            }
        }

        stage('App - Ansible Deploy') {
            steps {
                withCredentials([
                    sshUserPrivateKey(credentialsId: 'smartcampus-ssh', keyFileVariable: 'ANSIBLE_PRIVATE_KEY_FILE'),
                    file(credentialsId: 'vault-pass', variable: 'ANSIBLE_VAULT_PASSWORD_FILE')
                ]) {
                    dir("${APP_ANSIBLE_DIR}") {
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
