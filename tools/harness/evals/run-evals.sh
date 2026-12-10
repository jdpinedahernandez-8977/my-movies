#!/usr/bin/env bash
# Eval del linter de arquitectura.
#
# Para cada caso de cases.tsv: clona el arbol de fuentes en un directorio temporal,
# inyecta una mutacion conocida, ejecuta check-architecture.sh y compara la regla
# que se dispara con la esperada. Mide deteccion y falsos positivos.
#
#   bash tools/harness/evals/run-evals.sh            # tabla + resumen
#   bash tools/harness/evals/run-evals.sh --json     # ademas escribe evals-report.json

set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
CASES="$ROOT/tools/harness/evals/cases.tsv"
REPORT="$ROOT/tools/harness/evals/evals-report.json"
WANT_JSON=0
[ "${1:-}" = "--json" ] && WANT_JSON=1

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

# Arbol limpio de referencia (sin build/, sin .git)
PRISTINE="$WORK/pristine"
mkdir -p "$PRISTINE"
for d in domain data usecases testShared tools; do
  (cd "$ROOT" && find "$d" -path '*/build' -prune -o -type f -print 2>/dev/null) \
    | while IFS= read -r f; do
        mkdir -p "$PRISTINE/$(dirname "$f")"; cp "$ROOT/$f" "$PRISTINE/$f"
      done
done
mkdir -p "$PRISTINE/app"
(cd "$ROOT" && find app/src -type f -name '*.kt') | while IFS= read -r f; do
  mkdir -p "$PRISTINE/$(dirname "$f")"; cp "$ROOT/$f" "$PRISTINE/$f"
done

# Control: el arbol limpio no debe tener violaciones
if ! (cd "$PRISTINE" && bash tools/harness/check-architecture.sh > "$WORK/base.txt" 2>&1); then
  echo "ERROR: el arbol de referencia ya tiene violaciones; los evals no son interpretables."
  sed 's/^/  /' "$WORK/base.txt"
  exit 1
fi

TP=0; FN=0; FP=0; TN=0; UNEXPECTED=0
ROWS=""

printf '%-7s %-9s %-22s %-22s %s\n' "CASO" "TIPO" "ESPERADO" "DETECTADO" "RESULTADO"
printf '%s\n' "----------------------------------------------------------------------------------------"

while IFS=$'\t' read -r id expect status file mode payload; do
  case "$id" in ''|\#*) continue ;; esac

  SANDBOX="$WORK/case-$id"
  rm -rf "$SANDBOX"; cp -R "$PRISTINE" "$SANDBOX"

  MUT_FILE="$SANDBOX/$file" MUT_MODE="$mode" MUT_PAYLOAD="$payload" python3 -I - <<'PY'
import os, pathlib
p = pathlib.Path(os.environ["MUT_FILE"])
mode = os.environ["MUT_MODE"]
payload = os.environ["MUT_PAYLOAD"].replace("\\n", "\n")

if mode in ("create", "create+test"):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(payload + "\n", encoding="utf-8")
    if mode == "create+test":
        t = pathlib.Path(str(p).replace("/src/main/", "/src/test/").replace(".kt", "Test.kt"))
        t.parent.mkdir(parents=True, exist_ok=True)
        t.write_text(payload.replace("class ", "class ").rstrip() + "Test\n", encoding="utf-8")
else:
    lines = p.read_text(encoding="utf-8").splitlines()
    if mode == "import":
        at = next((i for i, l in enumerate(lines) if l.startswith("package ")), -1) + 1
        lines.insert(at, payload)
    else:  # body: justo antes de la ultima llave de cierre
        at = max(i for i, l in enumerate(lines) if l.strip() == "}")
        lines.insert(at, payload)
    p.write_text("\n".join(lines) + "\n", encoding="utf-8")
PY

  OUT="$(cd "$SANDBOX" && bash tools/harness/check-architecture.sh 2>&1)"
  DETECTED="$(printf '%s\n' "$OUT" | grep -oE '\[R[0-9]+-[a-z-]+\]' | tr -d '[]' | sort -u | paste -sd, - )"
  [ -z "$DETECTED" ] && DETECTED="-"

  if [ "$DETECTED" = "$expect" ]; then
    RESULT="OK"
    if [ "$expect" = "-" ]; then TN=$((TN+1)); else TP=$((TP+1)); fi
  else
    if [ "$expect" = "-" ]; then
      RESULT="FALSO POSITIVO"; FP=$((FP+1))
    elif [ "$DETECTED" = "-" ]; then
      RESULT="NO DETECTADO"; FN=$((FN+1))
    else
      RESULT="REGLA DISTINTA"; FN=$((FN+1))
    fi
    [ "$status" = "known-limitation" ] && RESULT="$RESULT (conocido)" || UNEXPECTED=$((UNEXPECTED+1))
  fi

  printf '%-7s %-9s %-22s %-22s %s\n' "$id" "$status" "$expect" "$DETECTED" "$RESULT"
  ROWS="$ROWS{\"id\":\"$id\",\"expect\":\"$expect\",\"detected\":\"$DETECTED\",\"status\":\"$status\",\"result\":\"$RESULT\"},"
done < "$CASES"

POS=$((TP + FN)); NEG=$((TN + FP)); TOTAL=$((POS + NEG))
echo
echo "Positivos (mutacion real): $POS   detectados: $TP   no detectados: $FN"
echo "Negativos (codigo legitimo): $NEG   limpios: $TN   falsos positivos: $FP"
python3 -I -c "
tp,fn,tn,fp=$TP,$FN,$TN,$FP
rec = tp/(tp+fn) if tp+fn else 0
prec = tp/(tp+fp) if tp+fp else 0
esp = tn/(tn+fp) if tn+fp else 0
print(f'Sensibilidad (recall): {rec:.3f}   Precision: {prec:.3f}   Especificidad: {esp:.3f}')
"
echo "Desviaciones no previstas: $UNEXPECTED"

if [ "$WANT_JSON" -eq 1 ]; then
  printf '{"total":%d,"tp":%d,"fn":%d,"tn":%d,"fp":%d,"unexpected":%d,"cases":[%s]}\n' \
    "$TOTAL" "$TP" "$FN" "$TN" "$FP" "$UNEXPECTED" "${ROWS%,}" > "$REPORT"
  echo "Informe: $REPORT"
fi

[ "$UNEXPECTED" -eq 0 ]
