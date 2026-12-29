#!/bin/sh
# Starts Jenkins, Mailpit and the two agents. Safe to run again.
set -eu
cd "$(dirname "$0")"

if [ ! -f .env ]; then
  (umask 077; echo "JENKINS_ADMIN_PASSWORD=$(openssl rand -hex 12)" > .env)
fi
. ./.env

docker compose build
docker compose up -d jenkins mailpit

echo "Waiting for Jenkins..."
tries=0
until curl -fs -o /dev/null http://localhost:8080/login; do
  tries=$((tries + 1))
  if [ "$tries" -ge 90 ]; then
    echo "Jenkins did not start. Look at: docker compose logs jenkins"
    exit 1
  fi
  sleep 2
done

# Jenkins creates one secret per agent. Read it, so the agent can connect.
secret() {
  printf 'user = "admin:%s"\n' "$JENKINS_ADMIN_PASSWORD" |
    curl -fsS -K - "http://localhost:8080/computer/$1/jenkins-agent.jnlp" |
    sed -n 's:.*<application-desc[^>]*><argument>\([0-9a-f]*\)</argument>.*:\1:p'
}
LINUX_AGENT_SECRET=$(secret linux-agent)
DOCKER_AGENT_SECRET=$(secret docker-agent)
if [ -z "$LINUX_AGENT_SECRET" ] || [ -z "$DOCKER_AGENT_SECRET" ]; then
  echo "Could not read the agent secrets."
  exit 1
fi

(umask 077; cat > .env <<EOF
JENKINS_ADMIN_PASSWORD=$JENKINS_ADMIN_PASSWORD
LINUX_AGENT_SECRET=$LINUX_AGENT_SECRET
DOCKER_AGENT_SECRET=$DOCKER_AGENT_SECRET
EOF
)
docker compose up -d

echo "Jenkins: http://localhost:8080 (user admin, password in jenkins/.env)"
echo "Mailpit: http://localhost:8025"
