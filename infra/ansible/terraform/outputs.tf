output "inventaire" {
  value = templatefile("${path.module}/hosts.tftpl", {
    noeuds   = local.noeuds
    db_host  = docker_container.db.name
    api_host = docker_container.noeud["api"].name
  })
}

output "app_url" {
  value = "http://localhost:${local.noeuds.front.externe}"
}
