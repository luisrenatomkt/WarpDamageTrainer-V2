#!/usr/bin/env sh
# Bootstrap reproduzível: baixa o Gradle 2.14.1 (versão compatível com ForgeGradle 2.1) e o executa.
# Execute com:  sh ./gradlew build
set -e
GRADLE_VERSION=2.14.1
BASE_DIR="$(cd "$(dirname "$0")" && pwd)"
DIST_DIR="$BASE_DIR/.gradle-dist"
GRADLE_HOME="$DIST_DIR/gradle-$GRADLE_VERSION"

if [ ! -x "$GRADLE_HOME/bin/gradle" ]; then
  mkdir -p "$DIST_DIR"
  ZIP="$DIST_DIR/gradle-$GRADLE_VERSION-bin.zip"
  URL="https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  echo "Baixando Gradle $GRADLE_VERSION ..."
  if command -v curl >/dev/null 2>&1; then
    curl -fL --retry 3 "$URL" -o "$ZIP"
  else
    wget -O "$ZIP" "$URL"
  fi
  unzip -q -o "$ZIP" -d "$DIST_DIR"
  chmod +x "$GRADLE_HOME/bin/gradle"
fi

exec "$GRADLE_HOME/bin/gradle" "$@"
