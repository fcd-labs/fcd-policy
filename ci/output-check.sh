#!/usr/bin/env bash
# S4 Output, with the real tool: reads basis/fcd.fcd.yaml the way FCD-pipeline reads fcd/*.fcd.yaml
# (the same yq image from ../fcd-pipeline/tools.env and the same expression as cfg_load), and checks what the
# pipeline needs: the steps in order, every step with a title and level, and the gates after and before steps.
# Policies: principles and perspectives are lists (Policy/<name>/spec/principles/0).
# Only reads. Usage: ci/output-check.sh [basis-dir]
set -euo pipefail
dir=$(cd "${1:-$(dirname "$0")/../basis}" && pwd)
root=$(cd "$(dirname "$0")/.." && pwd)
# shellcheck disable=SC1091
. "$root/../fcd-pipeline/tools.env"
flat=$(docker run --rm -v "$dir":/cfg:ro "$TOOL_YQ" ea \
  '. as $d | $d | .. | select(tag != "!!map" and tag != "!!seq") | ($d.kind + "/" + $d.metadata.name + "/" + (path | join("/"))) + "=" + (. | tostring)' \
  /cfg/fcd.fcd.yaml)
cfg() { printf '%s\n' "$flat" | awk -v k="$1/$2/$3=" 'index($0, k) == 1 { print substr($0, length(k) + 1); exit }'; }
cfg_list() { printf '%s\n' "$flat" | awk -v k="$1/$2/$3/" 'index($0, k) == 1 { r = substr($0, length(k) + 1); i = index(r, "="); n = substr(r, 1, i - 1)
  if (n ~ /^[0-9]+$/) print n "\t" substr(r, i + 1) }' | sort -n | cut -f2-; }
cfg_names() { printf '%s\n' "$flat" | awk -F/ -v k="$1" '$1 == k && !seen[$2]++ { print $2 }'; }
fail=0
bad() { echo "FOUT: $*"; fail=1; }
pipeline=$(cfg_names Pipeline | head -1)
[ -n "$pipeline" ] || bad "geen Pipeline"
steps=$(cfg_list Pipeline "$pipeline" spec/steps)
echo "stappen: $(printf '%s\n' "$steps" | paste -sd, -)"
for s in $steps; do
  [ -n "$(cfg Step "$s" metadata/title)" ] || bad "stap $s heeft geen titel"
  case "$(cfg Step "$s" spec/level)" in container|subProduct) ;; *) bad "stap $s heeft geen niveau container of subProduct" ;; esac
done
for g in $(cfg_names QualityGate); do
  after=$(cfg_list QualityGate "$g" spec/afterSteps); before=$(cfg_list QualityGate "$g" spec/beforeSteps)
  [ -n "$after$before" ] || bad "gate $g heeft geen afterSteps of beforeSteps"
  for s in $after $before; do printf '%s\n' "$steps" | grep -qx "$s" || bad "gate $g: stap $s staat niet in de Pipeline"; done
  echo "gate $g: na [$(printf '%s\n' "$after" | paste -sd, -)] vóór [$(printf '%s\n' "$before" | paste -sd, -)]"
done
for p in $(cfg_names Policy); do
  [ -n "$(cfg_list Policy "$p" spec/principles)" ] || echo "let op: policy $p heeft geen principle (alleen met een explain)"
  [ -n "$(cfg_list Policy "$p" spec/perspectives)" ] || echo "let op: policy $p heeft geen perspectief (alleen met een explain)"
done
echo "policies: $(cfg_names Policy | wc -l | tr -d ' '), met principles als lijst"
[ "$fail" -eq 0 ] && echo "ok: FCD-pipeline kan de output lezen"
exit "$fail"
