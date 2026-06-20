#! /bin/bash
# Startup script para la VM MVP de Synapse (Compute Engine).
# Instala Docker Engine + plugin Compose v2 en Debian 12.
set -euxo pipefail

export DEBIAN_FRONTEND=noninteractive

# Espera a que apt esté disponible (lock de cloud-init en el primer arranque).
for i in $(seq 1 30); do
  if apt-get update -y; then break; fi
  sleep 5
done

apt-get install -y ca-certificates curl gnupg

# Repositorio oficial de Docker.
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/debian/gpg \
  | gpg --dearmor -o /etc/apt/keyrings/docker.gpg
chmod a+r /etc/apt/keyrings/docker.gpg

. /etc/os-release
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] \
https://download.docker.com/linux/debian ${VERSION_CODENAME} stable" \
  > /etc/apt/sources.list.d/docker.list

apt-get update -y
apt-get install -y docker-ce docker-ce-cli containerd.io \
  docker-buildx-plugin docker-compose-plugin

systemctl enable --now docker

# Permite a los usuarios de OS Login usar docker sin sudo.
groupadd -f docker

echo "Docker $(docker --version) instalado. Compose: $(docker compose version)" \
  > /var/log/synapse-startup.done
