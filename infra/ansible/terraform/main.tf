terraform {
  required_version = ">= 1.10, < 2.0"

  required_providers {
    docker = {
      source  = "kreuzwerker/docker"
      version = "~> 4.2.0"
    }
  }
}

# WSL / Linux (Docker Desktop avec l'integration WSL activee)
provider "docker" {
  host = "unix:///var/run/docker.sock"
}

variable "db_password" {
  description = "Mot de passe PostgreSQL (TF_VAR_db_password)"
  type        = string
  sensitive   = true
}

locals {
  prefix = "smartcampus-tp7"

  # Un serveur vierge par entree : port SSH et port applicatif sur le poste
  noeuds = {
    api   = { groupe = "backend", ssh = 2231, interne = 8080, externe = 8295 }
    front = { groupe = "frontend", ssh = 2232, interne = 80, externe = 8290 }
  }
}

resource "docker_network" "app" {
  name = "${local.prefix}-net"
}

resource "docker_volume" "db_data" {
  name = "${local.prefix}-db-data"
}

resource "docker_image" "postgres" {
  name         = "postgres:16"
  keep_locally = true
}

resource "docker_container" "db" {
  name    = "${local.prefix}-db"
  image   = docker_image.postgres.image_id
  restart = "unless-stopped"

  env = [
    "POSTGRES_DB=smartcampus",
    "POSTGRES_USER=smartcampus",
    "POSTGRES_PASSWORD=${var.db_password}",
  ]

  networks_advanced {
    name = docker_network.app.name
  }

  volumes {
    volume_name    = docker_volume.db_data.name
    container_path = "/var/lib/postgresql/data"
  }

  healthcheck {
    test     = ["CMD-SHELL", "pg_isready -U smartcampus -d smartcampus"]
    interval = "5s"
    timeout  = "3s"
    retries  = 10
  }

  wait         = true
  wait_timeout = 90
}

resource "docker_image" "noeud" {
  name = "${local.prefix}-noeud:1.0"

  build {
    context = "${path.module}/noeud"
  }

  triggers = {
    dockerfile = filesha1("${path.module}/noeud/Dockerfile")
    cle        = filesha1("${path.module}/noeud/cle.pub")
  }
}

resource "docker_container" "noeud" {
  for_each = local.noeuds

  name     = "${local.prefix}-${each.key}"
  hostname = "${local.prefix}-${each.key}"
  image    = docker_image.noeud.image_id
  restart  = "unless-stopped"

  # Publies sur 127.0.0.1 seulement : rien n'est expose au reseau local
  ports {
    internal = 22
    external = each.value.ssh
    ip       = "127.0.0.1"
  }

  ports {
    internal = each.value.interne
    external = each.value.externe
    ip       = "127.0.0.1"
  }

  networks_advanced {
    name = docker_network.app.name
  }
}
