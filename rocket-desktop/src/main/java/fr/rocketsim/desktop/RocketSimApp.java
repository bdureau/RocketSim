package fr.rocketsim.desktop;

import fr.rocketsim.desktop.view.MainView;
import fr.rocketsim.desktop.viewmodel.MainViewModel;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Application JavaFX : simulateur 6-DDL TVC / gouvernes actives. */
public final class RocketSimApp extends Application {

    @Override
    public void start(Stage stage) {
        MainViewModel vm = new MainViewModel();
        MainView view = new MainView(vm, stage);
        Scene scene = new Scene(view, 1500, 920, true);
        scene.getStylesheets().add(getClass().getResource("/rocketsim.css").toExternalForm());
        stage.setTitle("RocketSim 6-DOF — TVC & gouvernes actives");
        stage.setScene(scene);
        stage.show();
        vm.loadDemo();
        // Options de démonstration : -Drocketsim.autorun=true lance directement la simulation
        if (Boolean.getBoolean("rocketsim.autorun")) vm.runSimulation();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
