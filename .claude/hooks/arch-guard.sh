#!/usr/bin/env bash
# PostToolUse (Write|Edit): avisa si el archivo recién escrito rompe una regla de capa.
# Avisa, no bloquea: el arreglo lo decide el agente; la puerta real es validate.sh.

set -uo pipefail

INPUT="$(cat)"
FILE="$(printf '%s' "$INPUT" | python3 -I -c 'import json,sys
try:
    d = json.load(sys.stdin)
    print(d.get("tool_input", {}).get("file_path", ""))
except Exception:
    print("")' 2>/dev/null)"

[ -z "$FILE" ] && exit 0
case "$FILE" in
  *.kt) ;;
  *) exit 0 ;;
esac
case "$FILE" in
  */build/*) exit 0 ;;
esac

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
[ -f "$ROOT/tools/harness/check-architecture.sh" ] || exit 0

OUT="$(bash "$ROOT/tools/harness/check-architecture.sh" "$FILE" 2>&1)" && exit 0

{
  echo "[harness] Reglas de arquitectura incumplidas en el archivo que acabas de escribir:"
  printf '%s\n' "$OUT" | grep -E '^\s+\S+:[0-9]+:' || printf '%s\n' "$OUT"
  echo "Reglas: docs/harness/10-architecture.md · Puerta de calidad: bash tools/harness/validate.sh"
} >&2
exit 2
