package fr.rocketsim.desktop;

import fr.rocketsim.core.i18n.I18n;
import fr.rocketsim.desktop.view.MainView;
import fr.rocketsim.desktop.viewmodel.MainViewModel;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Locale;
import java.util.prefs.Preferences;

import static fr.rocketsim.core.i18n.I18n.tr;

/**
 * Application JavaFX : simulateur 6-DDL TVC / gouvernes actives.
 * <p>
 * Langue : au premier lancement, celle du PC (anglais si elle n'est pas prise en charge).
 * Le choix fait dans la configuration est mémorisé (java.util.prefs) et appliqué
 * immédiatement en reconstruisant l'interface ; les réglages sont conservés et
 * les résultats sont recalculés dans la nouvelle langue.
 * Option de lancement : {@code -Drocketsim.lang=en|fr|es|de|it}.
 */
public final class RocketSimApp extends Application {
    private static final String PREF_LANG = "language";
    private final Preferences prefs = Preferences.userNodeForPackage(RocketSimApp.class);
    private Stage stage;
    private Scene scene;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        String choice = System.getProperty("rocketsim.lang", prefs.get(PREF_LANG, "auto"));
        applyLanguage(choice);

        MainViewModel vm = new MainViewModel();
        vm.languageChoice.set(choice);
        scene = new Scene(new javafx.scene.layout.Pane(), 1500, 920, true);
        scene.getStylesheets().add(getClass().getResource("/rocketsim.css").toExternalForm());
        install(vm);
        stage.setScene(scene);
        stage.show();
        vm.loadDemo();
        // Options de démonstration : -Drocketsim.autorun=true lance directement la simulation
        if (Boolean.getBoolean("rocketsim.autorun")) vm.runSimulation();
    }

    /** Installe une vue neuve liée au ViewModel et écoute les changements de langue. */
    private void install(MainViewModel vm) {
        stage.setTitle(tr("ui.app.title"));
        scene.setRoot(new MainView(vm, stage));
        vm.languageChoice.addListener((o, oldCode, code) -> {
            if (code == null || code.equals(oldCode)) return;
            prefs.put(PREF_LANG, code);
            applyLanguage(code);
            MainViewModel next = MainViewModel.after(vm);
            next.languageChoice.set(code);
            install(next);
        });
    }

    private static void applyLanguage(String code) {
        I18n.setLocale(code == null || code.equals("auto") ? I18n.systemLocale() : new Locale(code));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
