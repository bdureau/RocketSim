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
 * JavaFX application: 6-DOF TVC / active fin simulator.
 * <p>
 * Language: on first start, the language of the computer (English if it is not supported).
 * The choice made in the configuration is stored (java.util.prefs) and applied
 * immediately by rebuilding the interface; settings are kept and results are
 * recomputed in the new language.
 * Launch option: {@code -Drocketsim.lang=en|fr|es|de|it}.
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
        // Demo options: -Drocketsim.autorun=true starts the simulation directly
        if (Boolean.getBoolean("rocketsim.autorun")) vm.runSimulation();
    }

    /** Installs a fresh view bound to the ViewModel and listens for language changes. */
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
