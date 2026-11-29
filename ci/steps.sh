# shellcheck shell=bash
# How this product is linted, tested and built, read by `fcd ci` (fcd-pipeline).
# Steps, order, gates, thresholds and explains are in the own pipeline of fcd-policy (fcd/fcd-policy.fcd.yaml);
# here only facts about this product.

CI_COMPOSE_FILES="docker-compose.yml"
CI_SUBPRODUCT_CONTAINERS="policy-frontend policy-backend"
# The source of each container: unchanged version and code means the container skips its steps (own lifecycle).
CI_CONTAINER_PATHS="policy-frontend=policy/frontend
policy-backend=policy/backend contracts basis"
# Contract checks in the integration step: name=spec@url (inside the network of the environment)
CI_CONTRACT_TARGETS="policy-backend=contracts/policy-api.openapi.yaml@http://policy-backend:8080"
CI_READY_URL="http://policy-frontend:8080/api/v1/check"
# Test traffic says so (also needed: fcd-pipeline 0.7.0 stops on an empty CI_TEST_HEADERS with bash 3.2).
CI_TEST_HEADERS="X-FCD-Test: true"
CI_E2E_DIR="e2e"

MAVEN_PROJECTS="policy/backend"

mvn_r() { # project goals...
  local p=$1; shift
  docker run --rm -v "$R_REPO":/w -v fcd-m2:/root/.m2 -w "/w/$p" "$TOOL_MAVEN" mvn -B -q "$@"
}

ci_lint() { # [container]: ktlint (MIT) for Kotlin, Prettier (MIT) for the frontend
  local rc=0
  if [ -z "${1:-}" ] || [ "$1" = policy-backend ]; then
    echo "== ktlint policy/backend"
    mvn_r policy/backend com.github.gantsign.maven:ktlint-maven-plugin:3.7.1:check || rc=1
  fi
  if [ -z "${1:-}" ] || [ "$1" = policy-frontend ]; then
    echo "== prettier policy/frontend"
    docker run --rm -e npm_config_cache=/tmp/npm -v "$R_REPO/policy/frontend":/w:ro -w /w "$TOOL_NODE" \
      npx -y prettier@3.8.1 --check 'src/**/*.{ts,html,css}' || rc=1
  fi
  return $rc
}

ci_unit() { # [container]: the unit tests run in the image builds; the reports are exported
  local v
  if [ -z "${1:-}" ] || [ "$1" = policy-frontend ]; then
    v=$(ver_get "$R_REPO" POLICY_FRONTEND_VERSION); unit_from_dockerfile policy-frontend policy/frontend "" --build-arg "APP_VERSION=$v"
  fi
  if [ -z "${1:-}" ] || [ "$1" = policy-backend ]; then
    v=$(ver_get "$R_REPO" POLICY_BACKEND_VERSION); unit_from_dockerfile policy-backend . policy/backend/Dockerfile --build-arg "APP_VERSION=$v"
  fi
}

ci_freshness() { # facts only: one line "freshness|part|name|current|latest" per library with a newer version.
  # The threshold (how far behind is allowed) is in the own pipeline, not here. Returns 2 when it could not be determined.
  local p out failed=0
  for p in $MAVEN_PROJECTS; do
    echo "== maven $p"
    out=$(docker run --rm -v "$R_REPO":/w -v fcd-m2:/root/.m2 -w "/w/$p" "$TOOL_MAVEN" mvn -B \
      org.codehaus.mojo:versions-maven-plugin:2.25.2:display-dependency-updates -DprocessDependencyManagement=false 2>&1) || { failed=1; continue; }
    printf '%s\n' "$out" | grep -- ' -> ' | sed 's/^\[INFO\] *//' | awk 'NF { print "freshness|backend (maven)|" $1 "|" $(NF-2) "|" $NF }' | sort -u
  done
  echo "== npm frontend"
  docker build -q --target build -t fcd-tmp/fcd-policy-frontend-build "$R_REPO/policy/frontend" >/dev/null || failed=1
  out=$(docker run --rm fcd-tmp/fcd-policy-frontend-build npm outdated --parseable 2>/dev/null || true)
  local npm_awk='function ver(f) { return substr(f, match(f, /@[^@]*$/) + 1) } function name(f) { return substr(f, 1, match(f, /@[^@]*$/) - 1) }'
  printf '%s\n' "$out" | awk -F: "$npm_awk"' NF { print "freshness|frontend (npm)|" name($3) "|" ver($3) "|" ver($4) }'
  [ "$failed" -eq 1 ] && return 2
  return 0
}
