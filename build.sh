#!/usr/bin/env bash
# Build without Maven (JDK 17+ required; JavaFX SDK for the user interface).
#   ./build.sh                      -> compiles rocket-core, runs the tests if JUnit is provided
#   JAVAFX_LIB=/chemin/javafx-sdk/lib ./build.sh   -> compile aussi rocket-desktop
#   JUNIT_JAR=/chemin/junit-platform-console-standalone.jar ./build.sh
# With Maven (recommended): mvn package  then  mvn -pl rocket-desktop javafx:run
set -euo pipefail
cd "$(dirname "$0")"
OUT=build
rm -rf "$OUT" && mkdir -p "$OUT/core" "$OUT/desktop" "$OUT/test"

echo "== rocket-core"
javac -encoding UTF-8 --release 17 -d "$OUT/core" $(find rocket-core/src/main/java -name '*.java')
cp -r rocket-core/src/main/resources/. "$OUT/core/"
(cd "$OUT/core" && jar --create --file ../rocket-core.jar --main-class fr.rocketsim.core.cli.Main .)
echo "   -> $OUT/rocket-core.jar   (java -jar $OUT/rocket-core.jar --help)"

if [[ -n "${JUNIT_JAR:-}" ]]; then
  echo "== tests"
  javac -encoding UTF-8 --release 17 -cp "$OUT/core:$JUNIT_JAR" -d "$OUT/test" $(find rocket-core/src/test/java -name '*.java')
  cp rocket-core/src/test/resources/* "$OUT/test/"
  java -jar "$JUNIT_JAR" execute -cp "$OUT/core:$OUT/test" --select-package fr.rocketsim.core --disable-banner
fi

if [[ -n "${JAVAFX_LIB:-}" ]]; then
  echo "== rocket-desktop"
  javac -encoding UTF-8 --release 17 --module-path "$JAVAFX_LIB" --add-modules javafx.controls \
        -cp "$OUT/core" -d "$OUT/desktop" $(find rocket-desktop/src/main/java -name '*.java')
  cp rocket-desktop/src/main/resources/* "$OUT/desktop/"
  cat > "$OUT/run-desktop.sh" <<EOF
#!/usr/bin/env bash
cd "\$(dirname "\$0")"
java --module-path "$JAVAFX_LIB" --add-modules javafx.controls -cp core:desktop fr.rocketsim.desktop.RocketSimApp "\$@"
EOF
  chmod +x "$OUT/run-desktop.sh"
  echo "   -> $OUT/run-desktop.sh"
fi
