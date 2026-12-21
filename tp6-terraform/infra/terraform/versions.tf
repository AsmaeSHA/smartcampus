terraform {
  required_version = ">= 1.10, < 2.0"

  required_providers {
    docker = {
      source  = "kreuzwerker/docker"
      version = "~> 4.2.0"
    }
  }
}

# Windows natif (Docker Desktop). Sous Linux/WSL : "unix:///var/run/docker.sock".
# Sous macOS : socket du contexte actif (docker context inspect).
provider "docker" {
  host = "npipe:////.//pipe//docker_engine"
}
