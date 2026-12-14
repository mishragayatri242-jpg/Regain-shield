#!/bin/sh
# Regain Shield Gradle Wrapper (self-bootstrapping for GitHub Actions, AndroidIDE, Termux & Android Studio)
set -e

APP_HOME="$(cd "$(dirname "$0")" && pwd)"
WRAPPER_DIR="$APP_HOME/gradle/wrapper"
WRAPPER_JAR="$WRAPPER_DIR/gradle-wrapper.jar"
WRAPPER_PROPS="$WRAPPER_DIR/gradle-wrapper.properties"

mkdir -p "$WRAPPER_DIR"

if [ ! -f "$WRAPPER_PROPS" ]; then
  cat <<'EOF' > "$WRAPPER_PROPS"
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.10.2-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
EOF
fi

if [ ! -f "$WRAPPER_JAR" ]; then
  JAR_URL="https://raw.githubusercontent.com/gradle/gradle/v8.10.2/gradle/wrapper/gradle-wrapper.jar"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$JAR_URL" -o "$WRAPPER_JAR"
  elif command -v wget >/dev/null 2>&1; then
    wget -qO "$WRAPPER_JAR" "$JAR_URL"
  elif command -v gradle >/dev/null 2>&1; then
    exec gradle "$@"
  else
    echo "ERROR: curl, wget, or gradle is required to bootstrap gradle-wrapper.jar" >&2
    exit 1
  fi
fi

JAVACMD="${JAVA_HOME:+$JAVA_HOME/bin/}java"
exec "$JAVACMD" -Xmx1024m -Dorg.gradle.appname=gradlew -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
