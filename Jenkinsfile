
pipeline {
    agent any

    tools {
        jdk 'JDK17'
        maven 'Maven'
    }

    environment {
        TF_DIR = 'infra/terraform'
        TF_IN_AUTOMATION = 'true'
        ANSIBLE_DIR = 'infra/ansible'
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
                archiveArtifacts artifacts: 'backend/target/*.jar',
                                fingerprint: true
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
    }

    post {
        failure {
            echo 'Échec du pipeline'
        }
    }
}
