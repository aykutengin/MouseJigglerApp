# MouseJigglerApp

The Mouse Jiggler App is a lightweight JavaFX application that prevents your computer from going idle by simulating small, periodic mouse movements. This is useful for keeping your system active, preventing screen lock, or avoiding automatic logouts due to inactivity.

## Requirements
- JDK 25
- Maven (no `mvnw` wrapper is included)

## Build & run
```sh
mvn -q package
java -jar target/MouseJigglerApp-1.0-SNAPSHOT.jar
```

## Features
- Automatically moves the mouse cursor at set intervals.
- Minimalist and user-friendly interface.
- Low resource consumption.
- Prevents "Away" status on communication apps.

![img.png](img.png)
