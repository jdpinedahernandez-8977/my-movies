#!/usr/bin/env bash
# Comprueba el toolchain y exporta JAVA_HOME con un JDK 17.
# Uso directo:   bash tools/harness/env-check.sh
# Uso embebido:  source tools/harness/env-check.sh   (exporta JAVA_HOME)

harness_env_check() {
  local root status
  root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
  status=0

  echo "== Entorno =="

  # --- JDK 17 (AGP 8.5.2 lo exige; el JDK por defecto puede ser más nuevo) ---
  local jdk=""
  if [ -x /usr/libexec/java_home ]; then
    jdk="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
  fi
  if [ -z "$jdk" ] && [ -n "${JAVA_HOME:-}" ] && "$JAVA_HOME/bin/java" -version 2>&1 | grep -q '"17'; then
    jdk="$JAVA_HOME"
  fi
  if [ -z "$jdk" ]; then
    for c in /usr/lib/jvm/java-17-openjdk* "$HOME"/Library/Java/JavaVirtualMachines/*17*/Contents/Home; do
      [ -x "$c/bin/java" ] && jdk="$c" && break
    done
  fi

  if [ -n "$jdk" ]; then
    export JAVA_HOME="$jdk"
    echo "  [ok]   JDK 17: $JAVA_HOME"
  else
    echo "  [FAIL] No se encontró un JDK 17. AGP 8.5.2 lo requiere."
    echo "         macOS: brew install --cask corretto17"
    status=1
  fi

  # --- Android SDK ---
  if grep -q '^sdk.dir=' "$root/local.properties" 2>/dev/null; then
    local sdk
    sdk="$(grep '^sdk.dir=' "$root/local.properties" | cut -d= -f2-)"
    if [ -d "$sdk" ]; then
      echo "  [ok]   Android SDK: $sdk"
    else
      echo "  [FAIL] sdk.dir apunta a una ruta inexistente: $sdk"
      status=1
    fi
  elif [ -n "${ANDROID_HOME:-}" ] || [ -n "${ANDROID_SDK_ROOT:-}" ]; then
    echo "  [ok]   Android SDK vía variable de entorno"
  else
    echo "  [FAIL] Falta sdk.dir en local.properties (y no hay ANDROID_HOME)."
    status=1
  fi

  # --- Gradle wrapper ---
  if [ -x "$root/gradlew" ]; then
    echo "  [ok]   gradlew ejecutable"
  else
    echo "  [FAIL] gradlew no es ejecutable: chmod +x gradlew"
    status=1
  fi

  # --- Avisos (no bloquean) ---
  if [ ! -f "$root/app/google-services.json" ]; then
    echo "  [warn] Falta app/google-services.json: las features de IA no funcionarán en el dispositivo."
  fi

  return $status
}

# Si se ejecuta (no se hace source), informa con el código de salida.
if [ "${BASH_SOURCE[0]}" = "${0}" ]; then
  harness_env_check || exit 1
fi
