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
manifest=${IMAGE_MANIFEST:-}
if [ -n "$manifest" ]; then
    [ -f "$manifest" ] || { echo 'Missing image manifest' >&2; exit 1; }
    keys='AUTH_SERVICE_IMAGE_TAG PROFILE_SERVICE_IMAGE_TAG ORGANIZATION_SERVICE_IMAGE_TAG PROJECT_SERVICE_IMAGE_TAG ACCESS_SERVICE_IMAGE_TAG REPOSITORY_SERVICE_IMAGE_TAG IMPLEMENTATION_SERVICE_IMAGE_TAG REVIEW_SERVICE_IMAGE_TAG TRANSFER_SERVICE_IMAGE_TAG SEARCH_SERVICE_IMAGE_TAG NOTIFICATION_SERVICE_IMAGE_TAG API_GATEWAY_IMAGE_TAG FRONTEND_IMAGE_TAG'
    [ "$(wc -l < "$manifest" | tr -d '[:space:]')" -eq 13 ] || { echo 'Invalid image manifest length' >&2; exit 1; }
    for key in $keys; do
        count=$(grep -Ec "^$key=[0-9a-f]{64}$" "$manifest" || true)
        [ "$count" -eq 1 ] || { echo "Missing/invalid image tag: $key" >&2; exit 1; }
        unset "$key"
    done
fi
# Keep bind paths stable so each release does not recreate PostgreSQL merely because its init-script path changed.
mkdir -p "$DEPLOY_DIR/nginx" "$DEPLOY_DIR/postgres"
cp "$source_dir/compose.yml" "$DEPLOY_DIR/compose.yml"
cp "$source_dir/nginx/default.conf.template" "$DEPLOY_DIR/nginx/default.conf.template"
cp "$source_dir/nginx/proxy.conf" "$DEPLOY_DIR/nginx/proxy.conf"
cp "$source_dir/postgres/init.sh" "$DEPLOY_DIR/postgres/init.sh"
chmod 644 "$DEPLOY_DIR/nginx/default.conf.template" "$DEPLOY_DIR/nginx/proxy.conf" "$DEPLOY_DIR/postgres/init.sh"
export IMAGE_PREFIX IMAGE_TAG
compose() {
    if [ -n "$manifest" ]; then
        docker compose --project-name mirea-dev-hub --project-directory "$DEPLOY_DIR" \
            --env-file "$DEPLOY_DIR/.env" --env-file "$manifest" -f "$DEPLOY_DIR/compose.yml" "$@"
    else
        docker compose --project-name mirea-dev-hub --project-directory "$DEPLOY_DIR" \
            --env-file "$DEPLOY_DIR/.env" -f "$DEPLOY_DIR/compose.yml" "$@"
    fi
}
compose config --quiet
compose pull
compose up -d --wait --wait-timeout 600
# Template changes need a new nginx process even when its image and stable bind paths did not change.
compose up -d --force-recreate --no-deps --wait --wait-timeout 60 nginx
compose up -d --force-recreate --no-deps --wait --wait-timeout 120 api-gateway
if [ -n "$manifest" ]; then
    cp "$manifest" "$DEPLOY_DIR/image-tags.env"
fi
printf '%s\n' "$IMAGE_TAG" > "$DEPLOY_DIR/current-image-tag"
compose ps
