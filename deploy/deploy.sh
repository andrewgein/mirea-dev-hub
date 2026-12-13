#!/bin/sh
set -eu
umask 077
: "${DEPLOY_DIR:?Set DEPLOY_DIR}"
: "${IMAGE_PREFIX:?Set IMAGE_PREFIX}"
: "${IMAGE_TAG:?Set IMAGE_TAG}"
case "$DEPLOY_DIR" in /*) ;; *) echo 'DEPLOY_DIR must be absolute' >&2; exit 1;; esac
[ "$DEPLOY_DIR" != / ] || exit 1
case "$IMAGE_TAG" in *[!0-9a-f]*|'') echo 'IMAGE_TAG must be a commit SHA' >&2; exit 1;; esac
[ "${#IMAGE_TAG}" -eq 40 ] || exit 1
[ -f "$DEPLOY_DIR/.env" ] || { echo "Provision $DEPLOY_DIR/.env first" >&2; exit 1; }
[ -f "$DEPLOY_DIR/secrets/signing.p12" ] || { echo 'Provision the auth signing key first' >&2; exit 1; }
source_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
# Keep bind paths stable so each release does not recreate PostgreSQL merely because its init-script path changed.
mkdir -p "$DEPLOY_DIR/nginx" "$DEPLOY_DIR/postgres"
cp "$source_dir/compose.yml" "$DEPLOY_DIR/compose.yml"
cp "$source_dir/nginx/default.conf.template" "$DEPLOY_DIR/nginx/default.conf.template"
cp "$source_dir/nginx/proxy.conf" "$DEPLOY_DIR/nginx/proxy.conf"
cp "$source_dir/postgres/init.sh" "$DEPLOY_DIR/postgres/init.sh"
chmod 644 "$DEPLOY_DIR/nginx/default.conf.template" "$DEPLOY_DIR/nginx/proxy.conf" "$DEPLOY_DIR/postgres/init.sh"
export IMAGE_PREFIX IMAGE_TAG
compose() {
    docker compose --project-name mirea-dev-hub --project-directory "$DEPLOY_DIR" \
        --env-file "$DEPLOY_DIR/.env" -f "$DEPLOY_DIR/compose.yml" "$@"
}
compose config --quiet
compose pull
compose up -d --wait --wait-timeout 600
# Template changes need a new nginx process even when its image and stable bind paths did not change.
compose up -d --force-recreate --no-deps --wait --wait-timeout 60 nginx
printf '%s\n' "$IMAGE_TAG" > "$DEPLOY_DIR/current-image-tag"
compose ps
