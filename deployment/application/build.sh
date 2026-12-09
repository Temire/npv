#!/usr/bin/env bash
# Build every NPV image, tagged with the current commit: npv/<component>:<short-rev>.
#   deployment/application/build.sh [component ...]     (default: all eleven)
# Needs docker only (no JDK/Maven/root). Refuses a dirty tree so a tag always names real source.
# VITE_GOOGLE_MAPS_KEY (browser key, public by design) is taken from the environment if set.
set -euo pipefail
cd "$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
[[ -z "$(git status --porcelain -- backend frontend deployment)" ]] || { echo "commit first: tree is dirty" >&2; exit 1; }
rev=$(git rev-parse --short HEAD)
backends=(api-gateway npv-authorization-server npv-user-service npv-notification-service npv-file-service
          cdn-service npv-document-service npv-management-service npv-search-service)
frontends=(npv-web npv-web-admin)
targets=("$@"); [[ ${#targets[@]} -gt 0 ]] || targets=("${backends[@]}" "${frontends[@]}")
mkdir -p .build-logs
for t in "${targets[@]}"; do
  if [[ " ${frontends[*]} " == *" $t "* ]]; then
    args=(-f frontend/Dockerfile --build-arg APP="$t" --build-arg VITE_API_BASE_URL=https://npv-api.pario.ng/api/v1/
          --build-arg VITE_GOOGLE_MAPS_KEY="${VITE_GOOGLE_MAPS_KEY:-}" frontend)
  else
    args=(-f backend/Dockerfile --build-arg MODULE="$t" backend)
  fi
  echo "building npv/$t:$rev"
  docker build --label org.opencontainers.image.revision="$rev" -t "npv/$t:$rev" "${args[@]}" > ".build-logs/$t.log" 2>&1 \
    || { echo "FAILED $t (see .build-logs/$t.log)" >&2; exit 1; }
done
echo "built ${#targets[@]} image(s) at $rev; deploy with: NPV_RELEASE=$rev deployment/application/deploy.sh"
