#!/usr/bin/env bash
# Puerta de calidad del harness. Nada se da por terminado sin que esto dé PASS.
#
#   bash tools/harness/validate.sh            # arquitectura + tests
#   bash tools/harness/validate.sh --fast     # sólo arquitectura (segundos)
#   bash tools/harness/validate.sh --evals    # añade el eval del propio linter
#   bash tools/harness/validate.sh --offline  # pasa --offline a Gradle

set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"

FAST=0
EVALS=0
GRADLE_FLAGS=()
for arg in "$@"; do
  case "$arg" in
    --fast)    FAST=1 ;;
    --evals)   EVALS=1 ;;
    --offline) GRADLE_FLAGS+=(--offline) ;;
    *) echo "Opción desconocida: $arg"; exit 2 ;;
  esac
done

FAILED=()
STEPS=3
[ "$EVALS" -eq 1 ] && STEPS=4
step() { echo; echo "── $1 ─────────────────────────────────────────"; }

# ── 1. Entorno ────────────────────────────────────────────────────────────
step "1/${STEPS}  Entorno"
# shellcheck source=env-check.sh
source "$ROOT/tools/harness/env-check.sh"
if ! harness_env_check; then
  echo
  echo "RESULTADO: FAIL — el entorno no está listo."
  exit 1
fi

# ── 2. Arquitectura ───────────────────────────────────────────────────────
step "2/${STEPS}  Reglas de arquitectura"
if bash "$ROOT/tools/harness/check-architecture.sh"; then
  ARCH_OK=1
else
  ARCH_OK=0
  FAILED+=("arquitectura")
fi

# ── 3. Tests ──────────────────────────────────────────────────────────────
if [ "$FAST" -eq 1 ]; then
  step "3/${STEPS}  Tests"
  echo "  (omitidos: --fast)"
else
  step "3/${STEPS}  Tests"
  TASKS=(:domain:test :data:test :usecases:test :app:testDebugUnitTest)
  echo "  ./gradlew ${TASKS[*]}"
  if ./gradlew ${GRADLE_FLAGS[@]+"${GRADLE_FLAGS[@]}"} "${TASKS[@]}" > /tmp/harness-tests.log 2>&1; then
    echo "  [ok]   tests en verde"
  else
    echo "  [FAIL] tests en rojo:"
    grep -E "^(e: |.*FAILED|.*error:|> Task .* FAILED|[0-9]+ tests completed)" /tmp/harness-tests.log \
      | head -25 | sed 's/^/         /'
    echo "         log completo: /tmp/harness-tests.log"
    FAILED+=("tests")
  fi

  # Resumen de los informes JUnit
  python3 -I - <<'PY' 2>/dev/null || true
import glob, re
tot = fail = 0
for p in glob.glob("*/build/test-results/**/TEST-*.xml", recursive=True):
    s = open(p, encoding="utf-8", errors="replace").read(2000)
    tot  += int(re.search(r'tests="(\d+)"', s).group(1))
    fail += int(re.search(r'failures="(\d+)"', s).group(1)) + int(re.search(r'errors="(\d+)"', s).group(1))
if tot:
    print(f"         {tot} tests ejecutados, {fail} fallos")
PY
fi

# ── 4. Eval del linter (opcional) ─────────────────────────────────────────
if [ "$EVALS" -eq 1 ]; then
  step "4/${STEPS}  Eval del linter de arquitectura"
  if bash "$ROOT/tools/harness/evals/run-evals.sh" > /tmp/harness-evals.log 2>&1; then
    grep -E "^(Positivos|Negativos|Sensibilidad|Desviaciones)" /tmp/harness-evals.log | sed 's/^/  /'
    echo "  [ok]   sin desviaciones no previstas"
  else
    echo "  [FAIL] el eval encontró desviaciones no previstas:"
    grep -vE "OK$" /tmp/harness-evals.log | grep -E "^[A-Z0-9-]+ " | sed 's/^/         /'
    echo "         log completo: /tmp/harness-evals.log"
    FAILED+=("evals")
  fi
fi

# ── Resultado ─────────────────────────────────────────────────────────────
echo
echo "═══════════════════════════════════════════════════════"
if [ -z "${FAILED[*]:-}" ]; then
  echo "  RESULTADO: PASS"
  echo "═══════════════════════════════════════════════════════"
  exit 0
else
  echo "  RESULTADO: FAIL — ${FAILED[*]:-}"
  echo "  Siguiente paso: docs/harness/50-definition-of-done.md"
  echo "═══════════════════════════════════════════════════════"
  exit 1
fi
