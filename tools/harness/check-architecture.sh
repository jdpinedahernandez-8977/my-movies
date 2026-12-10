#!/usr/bin/env bash
# Linter de reglas de arquitectura (docs/harness/10-architecture.md).
#
#   bash tools/harness/check-architecture.sh              # todo el repo
#   bash tools/harness/check-architecture.sh a.kt b.kt    # sólo esos archivos (hook)
#
# Salida: una línea por violación, "ruta:línea: [REGLA] explicación".
# Código de salida 1 si hay alguna violación.

set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"

VIOLATIONS=0
CHECKED=0

# Archivos a revisar: los pasados por argumento, o todos los .kt fuera de build/
if [ "$#" -gt 0 ]; then
  FILES=()
  for f in "$@"; do
    case "$f" in
      /*) rel="${f#$ROOT/}" ;;
      *)  rel="$f" ;;
    esac
    [[ "$rel" == *.kt ]] || continue
    [[ "$rel" == *"/build/"* ]] && continue
    [ -f "$rel" ] && FILES+=("$rel")
  done
else
  FILES=()
  while IFS= read -r f; do
    FILES+=("$f")
  done < <(find domain data usecases app testShared -path '*/build' -prune -o -name '*.kt' -print 2>/dev/null | sort)
fi

report() { # report <archivo> <linea> <regla> <mensaje>
  echo "  $1:$2: [$3] $4"
  VIOLATIONS=$((VIOLATIONS + 1))
}

# scan_forbidden <archivo> <regex egrep> <regla> <mensaje>
scan_forbidden() {
  local file="$1" pattern="$2" rule="$3" msg="$4" line num
  while IFS=: read -r num line; do
    [ -n "$num" ] && report "$file" "$num" "$rule" "$msg → ${line# }"
  done < <(grep -nE "$pattern" "$file" 2>/dev/null | sed 's/:[[:space:]]*/:/')
}

FORBIDDEN_IN_PURE='^import (android\.|androidx\.|retrofit2\.|okhttp3\.|com\.google\.|org\.koin\.|io\.insert-koin|com\.bumptech\.|coil\.)'

for file in "${FILES[@]:-}"; do
  [ -z "${file:-}" ] && continue
  CHECKED=$((CHECKED + 1))
  base="$(basename "$file")"

  case "$file" in
    domain/src/main/*)
      scan_forbidden "$file" "$FORBIDDEN_IN_PURE" "R1-domain-puro" \
        "domain no puede depender de ningún framework"
      scan_forbidden "$file" '^import com\.juanpineda\.(data|usecases|mymovies)\.' "R1-domain-puro" \
        "domain es la capa más interna: no importa otras capas"
      ;;

    data/src/main/*)
      scan_forbidden "$file" "$FORBIDDEN_IN_PURE" "R2-data-sin-android" \
        "data define interfaces; las implementaciones Android viven en :app"
      scan_forbidden "$file" '^import com\.juanpineda\.(usecases|mymovies)\.' "R2-data-sin-android" \
        "data no puede depender de usecases ni de app"
      ;;

    usecases/src/main/*)
      scan_forbidden "$file" "$FORBIDDEN_IN_PURE" "R3-usecases-puro" \
        "un caso de uso sólo orquesta dominio y repositorios"
      scan_forbidden "$file" '^import com\.juanpineda\.mymovies\.' "R3-usecases-puro" \
        "usecases no puede depender del módulo app"
      ;;
  esac

  # --- Reglas de ViewModel (sólo código de producción) ---
  if [[ "$base" == *ViewModel.kt && "$file" == */src/main/* ]]; then
    scan_forbidden "$file" '(FirebaseAI\.instance|Retrofit\.Builder|Room\.databaseBuilder|GenerativeModel\()' \
      "R4-vm-sin-sdk" "un ViewModel no instancia SDKs: inyéctalo por constructor"
    scan_forbidden "$file" '(android\.util\.Log|^[[:space:]]*println\()' \
      "R5-vm-sin-log" "sin logging en el ViewModel: no es testeable en JVM"
    scan_forbidden "$file" '(^import android\.content\.Intent|startActivity\()' \
      "R6-vm-sin-navegacion" "la navegación la ejecuta la Activity; el ViewModel sólo emite el evento"
  fi

  # --- El SDK de IA sólo puede aparecer en el adaptador ---
  if [[ "$file" == */src/main/* && "$base" != *ChatAssistant.kt ]]; then
    scan_forbidden "$file" '^import com\.google\.firebase\.ai' "R7-sdk-ia-aislado" \
      "el SDK de Firebase AI sólo se usa en ChatAssistant.kt (ver 60-ai-guidelines.md)"
  fi
done

# --- R8: todo caso de uso tiene test (sólo en el escaneo completo) ---
if [ "$#" -eq 0 ]; then
  while IFS= read -r uc; do
    name="$(basename "$uc" .kt)"
    if [ ! -f "usecases/src/test/java/com/juanpineda/usecases/${name}Test.kt" ]; then
      report "$uc" 1 "R8-usecase-sin-test" \
        "falta usecases/src/test/java/com/juanpineda/usecases/${name}Test.kt"
    fi
  done < <(find usecases/src/main -name '*.kt' | sort)
fi

echo
if [ "$VIOLATIONS" -eq 0 ]; then
  echo "  check-architecture: OK ($CHECKED archivos)"
  exit 0
else
  echo "  check-architecture: $VIOLATIONS violación(es) en $CHECKED archivos"
  echo "  Reglas: docs/harness/10-architecture.md"
  exit 1
fi
