#!/usr/bin/env bash
# Rebuild and verify only the VLE BFF image; does not remove volumes or databases.
set -Eeuo pipefail

cd "$(dirname "$0")"

SRC="vle-bff/src/main/java/vn/edu/vle/bff/OAuth2ClientRegistrationConfig.java"
APP="vle-bff/src/main/resources/application.yml"

if [[ ! -f "$SRC" ]]; then
  echo "ERROR: Missing $SRC. Copy the FR-08 patch into this project first." >&2
  exit 1
fi
if [[ ! -f "$APP" ]]; then
  echo "ERROR: Missing $APP." >&2
  exit 1
fi
if ! grep -qE '^app:[[:space:]]*$' "$APP" || ! grep -qE '^  oidc:[[:space:]]*$' "$APP"; then
  echo "ERROR: application.yml is not the patched version (app.oidc section missing)." >&2
  exit 1
fi

 echo "[1/5] Validate Compose configuration..."
sudo docker compose config --quiet

echo "[2/5] Build BFF image from current source (no cache)..."
sudo docker compose build --no-cache --progress=plain vle-bff

IMAGE_ID="$(sudo docker compose images -q vle-bff | head -n 1)"
if [[ -z "$IMAGE_ID" ]]; then
  echo "ERROR: Could not find the rebuilt image for service vle-bff." >&2
  exit 1
fi

echo "[3/5] Inspect the JAR inside the rebuilt image before replacing the running container..."
TMP_JAR="$(mktemp /tmp/vle-bff-rebuilt.XXXXXX.jar)"
CID="$(sudo docker create "$IMAGE_ID")"
cleanup() {
  sudo docker rm -f "$CID" >/dev/null 2>&1 || true
  rm -f "$TMP_JAR"
}
trap cleanup EXIT
sudo docker cp "$CID:/app/app.jar" "$TMP_JAR" >/dev/null
sudo docker rm "$CID" >/dev/null
CID=""

if ! unzip -l "$TMP_JAR" | grep -q 'BOOT-INF/classes/vn/edu/vle/bff/OAuth2ClientRegistrationConfig.class'; then
  echo "ERROR: Rebuilt JAR still does not contain OAuth2ClientRegistrationConfig.class." >&2
  echo "The build did not package the patched Java class; do not recreate the container yet." >&2
  exit 1
fi
JAR_CONFIG="$(unzip -p "$TMP_JAR" BOOT-INF/classes/application.yml)"
if ! grep -qE '^app:[[:space:]]*$' <<<"$JAR_CONFIG" || ! grep -qE '^  oidc:[[:space:]]*$' <<<"$JAR_CONFIG"; then
  echo "ERROR: Rebuilt JAR does not contain the patched app.oidc configuration." >&2
  exit 1
fi
if grep -qE '^        provider:[[:space:]]*$' <<<"$JAR_CONFIG"; then
  echo "ERROR: JAR still contains the old Spring OIDC provider/discovery configuration." >&2
  exit 1
fi

echo "Verified: the rebuilt JAR contains OAuth2ClientRegistrationConfig.class and app.oidc settings."

echo "[4/5] Recreate only vle-bff (other services and volumes remain untouched)..."
sudo docker compose up -d --no-deps --force-recreate vle-bff

echo "[5/5] Current BFF status and recent log..."
sudo docker compose ps vle-bff
sudo docker compose logs --tail=80 --no-color vle-bff

echo "Done. No volumes were removed. If the BFF is Up, test http://localhost:8080/."
