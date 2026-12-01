package fr.rocketsim.desktop;

/**
 * Entry point of the standalone jar: a class that does not extend Application is
 * required to start JavaFX from the classpath ("shaded" jar).
 */
public final class Launcher {
    public static void main(String[] args) {
        RocketSimApp.main(args);
    }
}
