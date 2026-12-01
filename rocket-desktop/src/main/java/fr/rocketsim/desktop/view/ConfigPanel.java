package fr.rocketsim.desktop.view;

import fr.rocketsim.core.RocketSimProject;
import fr.rocketsim.core.actuator.ActiveFinConfig;
import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.actuator.TvcConfig;
import fr.rocketsim.core.control.TunerConfig;
import fr.rocketsim.core.motor.Motor;
import fr.rocketsim.core.motor.ThrustCurveClient;
import fr.rocketsim.core.sim.SimulationConfig;
import fr.rocketsim.desktop.viewmodel.MainViewModel;
import javafx.geometry.Insets;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

/** Panneau de configuration (modules 1 à 4) et commandes principales. */
public final class ConfigPanel extends ScrollPane {
    private final MainViewModel vm;
    private final Window owner;
    private final LineChart<Number, Number> thrustChart;
    private final VBox tvcBox = new VBox(), finBox = new VBox();

    public ConfigPanel(MainViewModel vm, Window owner) {
        this.vm = vm;
        this.owner = owner;
        RocketSimProject p = vm.getProject();
        setFitToWidth(true);
        setPrefWidth(370);

        // ---------------- Module 1 : fusée
        Button open = new Button("Importer .ork / .rkt…");
        open.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Fichier OpenRocket ou RockSim");
            fc.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("Fusées", "*.ork", "*.rkt"),
                    new FileChooser.ExtensionFilter("Tous", "*.*"));
            File f = fc.showOpenDialog(owner);
            if (f != null) vm.loadRocket(f);
        });
        Button demo = new Button("Démo");
        demo.setOnAction(e -> vm.loadDemo());
        Label info = new Label();
        info.getStyleClass().add("info-text");
        info.setWrapText(true);
        info.textProperty().bind(vm.rocketInfo);
        VBox rocketBox = new VBox(6, new HBox(6, open, demo), info);

        // ---------------- Module 2 : moteur
        ComboBox<Motor> motorBox = new ComboBox<>(vm.motors);
        motorBox.setMaxWidth(Double.MAX_VALUE);
        motorBox.valueProperty().bindBidirectional(vm.motor);
        motorBox.valueProperty().addListener((o, a, b) -> { if (b != null && b != a) vm.setMotor(b); });
        Button importMotor = new Button("Importer .eng / .rse…");
        importMotor.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Moteurs", "*.eng", "*.rse"));
            File f = fc.showOpenDialog(owner);
            if (f != null) vm.importMotor(f);
        });
        TextField tcName = new TextField();
        tcName.setPromptText("ex. F10, G8ST, H13");
        Button tcSearch = new Button("thrustcurve.org");
        tcSearch.setTooltip(new Tooltip("Recherche et téléchargement de la courbe officielle (API REST)"));
        tcSearch.setOnAction(e -> vm.searchThrustCurve(tcName.getText(), 0, this::chooseHit));
        HBox.setHgrow(tcName, Priority.ALWAYS);
        NumberAxis tx = new NumberAxis();
        tx.setLabel("t (s)");
        NumberAxis ty = new NumberAxis();
        ty.setLabel("F (N)");
        thrustChart = new LineChart<>(tx, ty);
        thrustChart.setCreateSymbols(false);
        thrustChart.setLegendVisible(false);
        thrustChart.setAnimated(false);
        thrustChart.setPrefHeight(170);
        vm.motor.addListener((o, a, b) -> updateThrustChart(b));
        VBox motorBoxV = new VBox(6, motorBox, new HBox(6, importMotor), new HBox(6, tcName, tcSearch), thrustChart);

        // ---------------- Module 3 : actionneurs
        ComboBox<ControlMode> mode = new ComboBox<>();
        mode.getItems().setAll(ControlMode.values());
        mode.setValue(p.getMode());
        mode.setMaxWidth(Double.MAX_VALUE);
        mode.valueProperty().addListener((o, a, b) -> {
            p.setMode(b);
            updateVisibility(b);
            vm.configChanged();
        });
        TvcConfig t = p.getTvc();
        GridPane tvcGrid = grid();
        int r = 0;
        addNum(tvcGrid, r++, "Pivot (mm depuis pointe, vide = auto)", () -> Double.isNaN(t.pivotX) ? Double.NaN : t.pivotX * 1000,
                v -> t.pivotX = Double.isNaN(v) ? Double.NaN : v / 1000, true);
        addNum(tvcGrid, r++, "Débattement max δmax (°)", () -> t.maxDeflectionDeg, v -> t.maxDeflectionDeg = v, false);
        addNum(tvcGrid, r++, "Vitesse servo (°/s)", () -> t.slewRateDegS, v -> t.slewRateDegS = v, false);
        addNum(tvcGrid, r++, "Latence (ms)", () -> t.latencyS * 1000, v -> t.latencyS = v / 1000, false);
        addNum(tvcGrid, r++, "Constante de temps servo (ms)", () -> t.servoTimeConstantS * 1000, v -> t.servoTimeConstantS = v / 1000, false);
        addNum(tvcGrid, r++, "Désalignement tangage (°)", () -> t.misalignmentPitchDeg, v -> t.misalignmentPitchDeg = v, false);
        tvcBox.getChildren().setAll(new Label("Cardan moteur (TVC)"), tvcGrid);

        ActiveFinConfig f = p.getFins();
        GridPane finGrid = grid();
        r = 0;
        addNum(finGrid, r++, "Bord d'attaque (mm depuis pointe)", () -> f.leadingEdgeX * 1000, v -> f.leadingEdgeX = v / 1000, false);
        addNum(finGrid, r++, "Corde emplanture (mm)", () -> f.rootChord * 1000, v -> f.rootChord = v / 1000, false);
        addNum(finGrid, r++, "Corde saumon (mm)", () -> f.tipChord * 1000, v -> f.tipChord = v / 1000, false);
        addNum(finGrid, r++, "Envergure (mm)", () -> f.span * 1000, v -> f.span = v / 1000, false);
        addNum(finGrid, r++, "Flèche (mm)", () -> f.sweep * 1000, v -> f.sweep = v / 1000, false);
        addNum(finGrid, r++, "Débattement max (°)", () -> f.maxDeflectionDeg, v -> f.maxDeflectionDeg = v, false);
        addNum(finGrid, r++, "Vitesse servo (°/s)", () -> f.slewRateDegS, v -> f.slewRateDegS = v, false);
        addNum(finGrid, r++, "Latence (ms)", () -> f.latencyS * 1000, v -> f.latencyS = v / 1000, false);
        addNum(finGrid, r++, "Masse gouvernes + servos (g)", () -> f.totalMass * 1000, v -> f.totalMass = v / 1000, false);
        ComboBox<ActiveFinConfig.Profile> prof = new ComboBox<>();
        prof.getItems().setAll(ActiveFinConfig.Profile.values());
        prof.setValue(f.profile);
        prof.valueProperty().addListener((o, a, b) -> { f.profile = b; vm.configChanged(); });
        finGrid.addRow(r, new Label("Profil"), prof);
        finBox.getChildren().setAll(new Label("Gouvernes / canards (4 en croix)"), finGrid,
                new Label("Avant le CG = canards, après le CG = gouvernes arrière."));
        updateVisibility(p.getMode());
        VBox actBox = new VBox(8, mode, tvcBox, finBox);

        // ---------------- Environnement
        SimulationConfig s = p.getSimConfig();
        s.windSpeed = 2.0;
        GridPane env = grid();
        r = 0;
        addNum(env, r++, "Vent moyen (m/s)", () -> s.windSpeed, v -> s.windSpeed = v, false);
        addNum(env, r++, "Vent venant de (°)", () -> s.windFromDeg, v -> s.windFromDeg = v, false);
        addNum(env, r++, "Turbulence Dryden σ (m/s)", () -> s.turbulenceSigma, v -> s.turbulenceSigma = v, false);
        addNum(env, r++, "Rafale 1-cos (m/s)", () -> s.gustAmplitude, v -> s.gustAmplitude = v, false);
        addNum(env, r++, "Début rafale (s)", () -> s.gustStart, v -> s.gustStart = v, false);
        addNum(env, r++, "Longueur de rampe (m)", () -> s.railLength, v -> s.railLength = v, false);
        addNum(env, r++, "Inclinaison rampe (°)", () -> s.railAngleDeg, v -> s.railAngleDeg = v, false);
        addNum(env, r++, "Tip-off sortie rampe (°/s)", () -> s.tipOffRateDegS, v -> s.tipOffRateDegS = v, false);
        addNum(env, r++, "Boucle de contrôle (Hz)", () -> s.controlRateHz, v -> s.controlRateHz = v, false);
        addNum(env, r++, "Bruit gyro (°/s RMS)", () -> s.gyroNoiseDegS, v -> s.gyroNoiseDegS = v, false);
        addNum(env, r++, "Altitude du site (m)", () -> s.siteAltitude, v -> s.siteAltitude = v, false);
        addNum(env, r++, "Asymétrie roulis Cl0", () -> p.getRollAsymmetryCl0(), p::setRollAsymmetryCl0, false);

        // ---------------- Module 4 : auto-tuner + critères
        TunerConfig tc = p.getTunerConfig();
        GridPane tun = grid();
        r = 0;
        ComboBox<TunerConfig.Method> method = new ComboBox<>();
        method.getItems().setAll(TunerConfig.Method.values());
        method.setValue(tc.method);
        method.valueProperty().addListener((o, a, b) -> { tc.method = b; vm.configChanged(); });
        tun.addRow(r++, new Label("Méthode"), method);
        addNum(tun, r++, "Erreur d'angle max θ (°)", () -> tc.maxAngleDeg, v -> tc.maxAngleDeg = v, false);
        addNum(tun, r++, "Vitesse angulaire max (°/s)", () -> tc.maxRateDegS, v -> tc.maxRateDegS = v, false);
        addNum(tun, r++, "Utilisation du débattement (0-1)", () -> tc.actuatorUsage, v -> tc.actuatorUsage = v, false);
        addNum(tun, r++, "Amortissement ζ (pôles)", () -> tc.damping, v -> tc.damping = v, false);
        addNum(tun, r++, "Marge de phase visée (°)", () -> tc.targetPhaseMarginDeg, v -> tc.targetPhaseMarginDeg = v, false);
        addNum(tun, r++, "Pas de séquencement (s)", () -> tc.sampleInterval, v -> tc.sampleInterval = v, false);
        CheckBox byVel = new CheckBox("Séquencement par la vitesse");
        byVel.setSelected(s.scheduleByVelocity);
        byVel.selectedProperty().addListener((o, a, b) -> { s.scheduleByVelocity = b; vm.configChanged(); });
        tun.add(byVel, 0, r++, 2, 1);
        addNum(tun, r++, "Critère inclinaison (°)", () -> s.instabilityTiltDeg, v -> s.instabilityTiltDeg = v, false);
        addNum(tun, r++, "Critère incidence α (°)", () -> s.instabilityAlphaDeg, v -> s.instabilityAlphaDeg = v, false);
        addNum(tun, r++, "Critère vitesse angulaire (°/s)", () -> s.instabilityRateDegS, v -> s.instabilityRateDegS = v, false);

        // ---------------- commandes
        Button tune = new Button("① Calculer les gains");
        tune.getStyleClass().add("primary");
        tune.setMaxWidth(Double.MAX_VALUE);
        tune.setOnAction(e -> vm.runTune());
        Button sim = new Button("② Simuler le vol 6-DDL");
        sim.getStyleClass().add("primary");
        sim.setMaxWidth(Double.MAX_VALUE);
        sim.setOnAction(e -> vm.runSimulation());
        Button stop = new Button("Arrêter");
        stop.setOnAction(e -> vm.cancel());
        tune.disableProperty().bind(vm.busy);
        sim.disableProperty().bind(vm.busy);
        Button exH = new Button("Export .h");
        exH.setOnAction(e -> save("gains_tvc.h", "En-tête C/C++", "*.h", vm::exportHeader));
        Button exJ = new Button("Export .json");
        exJ.setOnAction(e -> save("gains_tvc.json", "JSON", "*.json", vm::exportJson));
        Button exC = new Button("Télémétrie .csv");
        exC.setOnAction(e -> save("telemetrie.csv", "CSV", "*.csv", vm::exportCsv));
        VBox actions = new VBox(6, tune, sim, new HBox(6, stop, exH, exJ, exC));
        actions.setPadding(new Insets(8));

        VBox content = new VBox(4,
                pane("1 · Fusée (OpenRocket / RockSim)", rocketBox, true),
                pane("2 · Moteur (ThrustCurve)", motorBoxV, true),
                pane("3 · Actionneurs", actBox, true),
                pane("Environnement & simulation", env, false),
                pane("4 · Auto-tuner & critères de stabilité", tun, false),
                actions);
        content.setPadding(new Insets(4));
        setContent(content);
    }

    private void updateVisibility(ControlMode m) {
        tvcBox.setVisible(m.hasTvc());
        tvcBox.setManaged(m.hasTvc());
        finBox.setVisible(m.hasFins());
        finBox.setManaged(m.hasFins());
    }

    private void chooseHit(List<ThrustCurveClient.SearchHit> hits) {
        if (hits.isEmpty()) return;
        ChoiceDialog<ThrustCurveClient.SearchHit> d = new ChoiceDialog<>(hits.get(0), hits);
        d.setTitle("thrustcurve.org");
        d.setHeaderText("Choisissez le moteur à télécharger");
        d.initOwner(owner);
        d.showAndWait().ifPresent(vm::downloadThrustCurve);
    }

    private void updateThrustChart(Motor m) {
        thrustChart.getData().clear();
        if (m == null) return;
        XYChart.Series<Number, Number> s = new XYChart.Series<>();
        double[] t = m.getTimePoints(), f = m.getThrustPoints();
        for (int i = 0; i < t.length; i++) s.getData().add(new XYChart.Data<>(t[i], f[i]));
        thrustChart.getData().add(s);
        thrustChart.setTitle(m.getDisplayName());
    }

    private interface FileAction { void apply(File f); }

    private void save(String name, String desc, String ext, FileAction a) {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName(name);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(desc, ext));
        File f = fc.showSaveDialog(owner);
        if (f != null) a.apply(f);
    }

    private static TitledPane pane(String title, javafx.scene.Node content, boolean expanded) {
        TitledPane tp = new TitledPane(title, content);
        tp.setExpanded(expanded);
        return tp;
    }

    private static GridPane grid() {
        GridPane g = new GridPane();
        g.setHgap(6);
        g.setVgap(4);
        return g;
    }

    /** Champ numérique : la valeur est appliquée sur Entrée ou perte de focus. */
    private void addNum(GridPane g, int row, String label, DoubleSupplier get, DoubleConsumer set, boolean allowEmpty) {
        TextField tf = new TextField(fmt(get.getAsDouble()));
        tf.setPrefColumnCount(7);
        Runnable apply = () -> {
            String txt = tf.getText().trim().replace(',', '.');
            try {
                double v = txt.isEmpty() && allowEmpty ? Double.NaN : Double.parseDouble(txt);
                set.accept(v);
                tf.getStyleClass().remove("invalid");
                vm.configChanged();
            } catch (NumberFormatException ex) {
                if (!tf.getStyleClass().contains("invalid")) tf.getStyleClass().add("invalid");
            }
        };
        tf.setOnAction(e -> apply.run());
        tf.focusedProperty().addListener((o, was, is) -> { if (!is) apply.run(); });
        // Rafraîchir l'affichage quand la fusée change (valeurs par défaut recalculées)
        vm.rocket.addListener((o, a, b) -> tf.setText(fmt(get.getAsDouble())));
        Label l = new Label(label);
        l.setWrapText(true);
        l.setPrefWidth(210);
        g.addRow(row, l, tf);
    }

    private static String fmt(double v) {
        if (Double.isNaN(v)) return "";
        if (v == Math.rint(v) && Math.abs(v) < 1e6) return String.valueOf((long) v);
        return String.format(Locale.ROOT, "%.4g", v);
    }
}
