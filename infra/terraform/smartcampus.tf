# ------------------------------------------------------------------
# Déploiement de l'application SmartCampus (PostgreSQL + backend + frontend)
# Équivalent Terraform du fichier compose.yaml du dépôt.
# Prérequis : le .jar doit exister (mvn -B clean package -DskipTests
# dans backend/) avant terraform apply.
# ------------------------------------------------------------------

variable "db_password" {
  description = "Mot de passe PostgreSQL (fourni dans terraform.tfvars, jamais dans Git)"
  type        = string
  sensitive   = true
}

variable "front_port" {
  description = "Port local du frontend SmartCampus"
  type        = number
  default     = 8090
}

variable "api_port" {
  description = "Port local de l'API SmartCampus"
  type        = number
  default     = 8095
}

locals {
  backend_dir  = "${path.module}/../../backend"
  frontend_dir = "${path.module}/../../frontend"
  db_name     = "smartcampus"
  db_user     = "smartcampus"
}

# Réseau privé : l'API joint la base par son nom de conteneur
resource "docker_network" "smartcampus" {
  name = "${local.prefix}-net"
}

# Volume : les données de la base survivent à la recréation du conteneur
resource "docker_volume" "db_data" {
  name = "${local.prefix}-db-data"
}

# ---------------------------- Base de données ----------------------
resource "docker_image" "postgres" {
  name         = "postgres:16"
  keep_locally = true
}

resource "docker_container" "db" {
  name  = "${local.prefix}-db"
  image = docker_image.postgres.image_id

  env = [
    "POSTGRES_DB=${local.db_name}",
    "POSTGRES_USER=${local.db_user}",
    "POSTGRES_PASSWORD=${var.db_password}",
  ]

  networks_advanced {
    name = docker_network.smartcampus.name
  }

  volumes {
    volume_name    = docker_volume.db_data.name
    container_path = "/var/lib/postgresql/data"
  }

  healthcheck {
    test     = ["CMD-SHELL", "pg_isready -U ${local.db_user} -d ${local.db_name}"]
    interval = "5s"
    timeout  = "3s"
    retries  = 10
  }

  # Terraform attend que la base soit "healthy" avant de continuer
  wait         = true
  wait_timeout = 90
}

# ---------------------------- Backend Spring Boot ------------------
resource "docker_image" "api" {
  name = "smartcampus:tf"

  build {
    context = local.backend_dir
  }

  # Reconstruit l'image quand le .jar ou le Dockerfile change
  triggers = {
    jar        = sha1(join("", [for f in fileset("${local.backend_dir}/target", "*.jar") : filesha1("${local.backend_dir}/target/${f}")]))
    dockerfile = filesha1("${local.backend_dir}/Dockerfile")
  }
}

resource "docker_container" "api" {
  name  = "${local.prefix}-api"
  image = docker_image.api.image_id

  env = [
    "SERVER_PORT=8080",
    "SPRING_PROFILES_ACTIVE=dev",
    "SPRING_DATASOURCE_URL=jdbc:postgresql://${docker_container.db.name}:5432/${local.db_name}",
    "SPRING_DATASOURCE_USERNAME=${local.db_user}",
    "SPRING_DATASOURCE_PASSWORD=${var.db_password}",
  ]

  ports {
    internal = 8080
    external = var.api_port
    ip       = "127.0.0.1"
  }

  networks_advanced {
    name = docker_network.smartcampus.name
  }
}

# ---------------------------- Frontend React (Nginx) ---------------
resource "docker_image" "front" {
  name = "smartcampus-front:tf"

  build {
    context = local.frontend_dir
  }

  # Reconstruit l'image quand le code du frontend change
  triggers = {
       src = sha1(join("", [for f in setunion(
      fileset(local.frontend_dir, "src/**"),
      fileset(local.frontend_dir, "nginx/*"),
      ["index.html", "package.json", "package-lock.json", "Dockerfile"]
    ) : filesha1("${local.frontend_dir}/${f}")]))
    }
}

resource "docker_container" "front" {
  name  = "${local.prefix}-front-app"
  image = docker_image.front.image_id

  # Nginx transmet /api au conteneur du backend, par son nom sur le réseau
  env = [
    "API_UPSTREAM=http://${docker_container.api.name}:8080",
  ]

  ports {
    internal = 80
    external = var.front_port
    ip       = "127.0.0.1"
  }

  networks_advanced {
    name = docker_network.smartcampus.name
  }
}

output "api_url" {
  value = "http://localhost:${var.api_port}"
}

output "app_url" {
  value = "http://localhost:${var.front_port}"
}
