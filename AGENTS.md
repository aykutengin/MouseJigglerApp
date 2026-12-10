# AGENTS.md

JavaFX desktop app that keeps the machine awake by nudging the mouse 1–5 px on a
randomized interval. Java 25 + JavaFX 25, Maven, Java Platform Module System.
(The README says "Swing" — that is stale; the UI is JavaFX.)

## Build & run
- `mvn` is NOT on PATH and there is no `mvnw`. Use IntelliJ's bundled Maven
  (this machine: `C:\Program Files\JetBrains\IntelliJ IDEA Community Edition\plugins\maven-plugin\lib\maven3\bin\mvn.cmd`)
  or add Maven to PATH.
- Package (compiles + builds shaded fat jar): `mvn -q package`
- Run: `java -jar target\MouseJigglerApp-1.0-SNAPSHOT.jar`
- `mvn javafx:run` does NOT work — there is no `javafx-maven-plugin`.
- No tests and no `src/test`. Do not add a test framework unless asked; verify
  with `mvn package`.

## Architecture (non-obvious)
- Entrypoint is `org.engin.Launcher` (shade `Main-Class`), a non-`Application`
  wrapper delegating to `MouseJigglerApp`. Keep it that way so `java -jar`
  works; do not point `Main-Class` at the JavaFX `Application` subclass.
- UI is built programmatically in `MouseJigglerApp.start(...)`. `javafx.fxml` is
  a dependency but there are NO `.fxml` files.
- `JigglerEngine` runs the loop on a virtual thread (`Thread.ofVirtual()`); all
  JavaFX UI and `javafx.scene.robot.Robot` access goes through
  `Platform.runLater`. Keep Robot/UI calls on the FX thread.
- `module-info.java` is authoritative: a new dependency/package needs matching
  `requires` / `exports` / `opens`.
- `dependency-reduced-pom.xml` and `target/` are shade/build artifacts — never
  edit them by hand.
- Stop uses the `volatile boolean running` flag; the loop re-checks it and calls
  `stop()` in `finally`. Preserve this emergency-stop path.

## Conventions
- Logging: `java.util.logging.Logger`, not `System.out`.
- Mouse movement: 1–5 px, randomized intervals (mimic human input).
- Keep dependencies minimal, UI non-blocking, behavior cross-platform.
