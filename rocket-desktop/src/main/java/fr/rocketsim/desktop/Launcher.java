package fr.rocketsim.desktop;

/**
 * Point d'entrée du jar autonome : une classe qui n'étend pas Application est
 * nécessaire pour lancer JavaFX depuis le classpath (jar "shadé").
 */
public final class Launcher {
    public static void main(String[] args) {
        RocketSimApp.main(args);
    }
}
