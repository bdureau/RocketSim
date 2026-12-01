package fr.rocketsim.desktop.view;

import static fr.rocketsim.core.i18n.I18n.tr;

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
import javafx.util.StringConverter;
import fr.rocketsim.core.i18n.I18n;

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

        // ---------------- Langue de l'interface (défaut : langue du PC)
        ComboBox<String> lang = new ComboBox<>();
        lang.getItems().add("auto");
        for (Locale l : I18n.SUPPORTED) lang.getItems().add(l.getLanguage());
        lang.setConverter(new StringConverter<>() {
            @Override
            public String toString(String code) {
                if (code == null) return "";
                if (code.equals("auto")) return tr("ui.lang.auto", I18n.nativeName(I18n.systemLocale()));
                return I18n.nativeName(new Locale(code));
            }

            @Override
            public String fromString(String s) { return s; }
        });
        lang.setValue(vm.languageChoice.get());
        lang.disableProperty().bind(vm.busy);
        lang.valueProperty().addListener((o, a, b) -> { if (b != null && !b.equals(a)) vm.languageChoice.set(b); });
        lang.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lang, Priority.ALWAYS);
        Label langLabel = new Label(tr("ui.language"));
        langLabel.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        HBox langBox = new HBox(8, langLabel, lang);
        langBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        langBox.setPadding(new Insets(4, 4, 6, 4));

        // ---------------- Module 1 : fusée
        Button open = new Button(tr("ui.cfg.importRocket"));
        open.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle(tr("ui.cfg.rocketFileTitle"));
            fc.getExtensionFilters().addAll(new FileChooser.ExtensionFilter(tr("ui.file.rockets"), "*.ork", "*.rkt"),
                    new FileChooser.ExtensionFilter(tr("ui.file.all"), "*.*"));
            File f = fc.showOpenDialog(owner);
            if (f != null) vm.loadRocket(f);
        });
        Button demo = new Button(tr("ui.cfg.demo"));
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
        Button importMotor = new Button(tr("ui.cfg.importMotor"));
        importMotor.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(tr("ui.file.motors"), "*.eng", "*.rse"));
            File f = fc.showOpenDialog(owner);
            if (f != null) vm.importMotor(f);
        });
        TextField tcName = new TextField();
        tcName.setPromptText(tr("ui.cfg.tcPrompt"));
        Button tcSearch = new Button("thrustcurve.org");
        tcSearch.setTooltip(new Tooltip(tr("ui.cfg.tcTooltip")));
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
        updateThrustChart(vm.motor.get());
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
        addNum(tvcGrid, r++, tr("ui.cfg.tvc.pivot"), () -> Double.isNaN(t.pivotX) ? Double.NaN : t.pivotX * 1000,
                v -> t.pivotX = Double.isNaN(v) ? Double.NaN : v / 1000, true);
        addNum(tvcGrid, r++, tr("ui.cfg.tvc.max"), () -> t.maxDeflectionDeg, v -> t.maxDeflectionDeg = v, false);
        addNum(tvcGrid, r++, tr("ui.cfg.servoSpeed"), () -> t.slewRateDegS, v -> t.slewRateDegS = v, false);
        addNum(tvcGrid, r++, tr("ui.cfg.latency"), () -> t.latencyS * 1000, v -> t.latencyS = v / 1000, false);
        addNum(tvcGrid, r++, tr("ui.cfg.tvc.tau"), () -> t.servoTimeConstantS * 1000, v -> t.servoTimeConstantS = v / 1000, false);
        addNum(tvcGrid, r++, tr("ui.cfg.tvc.misalign"), () -> t.misalignmentPitchDeg, v -> t.misalignmentPitchDeg = v, false);
        tvcBox.getChildren().setAll(new Label(tr("ui.cfg.tvc.title")), tvcGrid);

        ActiveFinConfig f = p.getFins();
        GridPane finGrid = grid();
        r = 0;
        addNum(finGrid, r++, tr("ui.cfg.fin.le"), () -> f.leadingEdgeX * 1000, v -> f.leadingEdgeX = v / 1000, false);
        addNum(finGrid, r++, tr("ui.cfg.fin.root"), () -> f.rootChord * 1000, v -> f.rootChord = v / 1000, false);
        addNum(finGrid, r++, tr("ui.cfg.fin.tip"), () -> f.tipChord * 1000, v -> f.tipChord = v / 1000, false);
        addNum(finGrid, r++, tr("ui.cfg.fin.span"), () -> f.span * 1000, v -> f.span = v / 1000, false);
        addNum(finGrid, r++, tr("ui.cfg.fin.sweep"), () -> f.sweep * 1000, v -> f.sweep = v / 1000, false);
        addNum(finGrid, r++, tr("ui.cfg.fin.max"), () -> f.maxDeflectionDeg, v -> f.maxDeflectionDeg = v, false);
        addNum(finGrid, r++, tr("ui.cfg.servoSpeed"), () -> f.slewRateDegS, v -> f.slewRateDegS = v, false);
        addNum(finGrid, r++, tr("ui.cfg.latency"), () -> f.latencyS * 1000, v -> f.latencyS = v / 1000, false);
        addNum(finGrid, r++, tr("ui.cfg.fin.mass"), () -> f.totalMass * 1000, v -> f.totalMass = v / 1000, false);
        ComboBox<ActiveFinConfig.Profile> prof = new ComboBox<>();
        prof.getItems().setAll(ActiveFinConfig.Profile.values());
        prof.setValue(f.profile);
        prof.valueProperty().addListener((o, a, b) -> { f.profile = b; vm.configChanged(); });
        finGrid.addRow(r, new Label(tr("ui.cfg.fin.profile")), prof);
        finBox.getChildren().setAll(new Label(tr("ui.cfg.fin.title")), finGrid,
                new Label(tr("ui.cfg.fin.hint")));
        updateVisibility(p.getMode());
        VBox actBox = new VBox(8, mode, tvcBox, finBox);

        // ---------------- Environnement
        SimulationConfig s = p.getSimConfig();
        GridPane env = grid();
        r = 0;
        addNum(env, r++, tr("ui.cfg.env.wind"), () -> s.windSpeed, v -> s.windSpeed = v, false);
        addNum(env, r++, tr("ui.cfg.env.windFrom"), () -> s.windFromDeg, v -> s.windFromDeg = v, false);
        addNum(env, r++, tr("ui.cfg.env.turb"), () -> s.turbulenceSigma, v -> s.turbulenceSigma = v, false);
        addNum(env, r++, tr("ui.cfg.env.gust"), () -> s.gustAmplitude, v -> s.gustAmplitude = v, false);
        addNum(env, r++, tr("ui.cfg.env.gustStart"), () -> s.gustStart, v -> s.gustStart = v, false);
        addNum(env, r++, tr("ui.cfg.env.rail"), () -> s.railLength, v -> s.railLength = v, false);
        addNum(env, r++, tr("ui.cfg.env.railAngle"), () -> s.railAngleDeg, v -> s.railAngleDeg = v, false);
        addNum(env, r++, tr("ui.cfg.env.tipoff"), () -> s.tipOffRateDegS, v -> s.tipOffRateDegS = v, false);
        addNum(env, r++, tr("ui.cfg.env.rate"), () -> s.controlRateHz, v -> s.controlRateHz = v, false);
        addNum(env, r++, tr("ui.cfg.env.gyro"), () -> s.gyroNoiseDegS, v -> s.gyroNoiseDegS = v, false);
        addNum(env, r++, tr("ui.cfg.env.site"), () -> s.siteAltitude, v -> s.siteAltitude = v, false);
        addNum(env, r++, tr("ui.cfg.env.rollAsym"), () -> p.getRollAsymmetryCl0(), p::setRollAsymmetryCl0, false);

        // ---------------- Module 4 : auto-tuner + critères
        TunerConfig tc = p.getTunerConfig();
        GridPane tun = grid();
        r = 0;
        ComboBox<TunerConfig.Method> method = new ComboBox<>();
        method.getItems().setAll(TunerConfig.Method.values());
        method.setValue(tc.method);
        method.valueProperty().addListener((o, a, b) -> { tc.method = b; vm.configChanged(); });
        tun.addRow(r++, new Label(tr("ui.cfg.tun.method")), method);
        addNum(tun, r++, tr("ui.cfg.tun.maxAngle"), () -> tc.maxAngleDeg, v -> tc.maxAngleDeg = v, false);
        addNum(tun, r++, tr("ui.cfg.tun.maxRate"), () -> tc.maxRateDegS, v -> tc.maxRateDegS = v, false);
        addNum(tun, r++, tr("ui.cfg.tun.usage"), () -> tc.actuatorUsage, v -> tc.actuatorUsage = v, false);
        addNum(tun, r++, tr("ui.cfg.tun.damping"), () -> tc.damping, v -> tc.damping = v, false);
        addNum(tun, r++, tr("ui.cfg.tun.pm"), () -> tc.targetPhaseMarginDeg, v -> tc.targetPhaseMarginDeg = v, false);
        addNum(tun, r++, tr("ui.cfg.tun.step"), () -> tc.sampleInterval, v -> tc.sampleInterval = v, false);
        CheckBox byVel = new CheckBox(tr("ui.cfg.tun.byVel"));
        byVel.setSelected(s.scheduleByVelocity);
        byVel.selectedProperty().addListener((o, a, b) -> { s.scheduleByVelocity = b; vm.configChanged(); });
        tun.add(byVel, 0, r++, 2, 1);
        addNum(tun, r++, tr("ui.cfg.crit.tilt"), () -> s.instabilityTiltDeg, v -> s.instabilityTiltDeg = v, false);
        addNum(tun, r++, tr("ui.cfg.crit.alpha"), () -> s.instabilityAlphaDeg, v -> s.instabilityAlphaDeg = v, false);
        addNum(tun, r++, tr("ui.cfg.crit.rate"), () -> s.instabilityRateDegS, v -> s.instabilityRateDegS = v, false);

        // ---------------- commandes
        Button tune = new Button(tr("ui.btn.tune"));
        tune.getStyleClass().add("primary");
        tune.setMaxWidth(Double.MAX_VALUE);
        tune.setOnAction(e -> vm.runTune());
        Button sim = new Button(tr("ui.btn.simulate"));
        sim.getStyleClass().add("primary");
        sim.setMaxWidth(Double.MAX_VALUE);
        sim.setOnAction(e -> vm.runSimulation());
        Button stop = new Button(tr("ui.btn.stop"));
        stop.setOnAction(e -> vm.cancel());
        tune.disableProperty().bind(vm.busy);
        sim.disableProperty().bind(vm.busy);
        Button exH = new Button(tr("ui.btn.exportH"));
        exH.setOnAction(e -> save("gains_tvc.h", tr("ui.file.header"), "*.h", vm::exportHeader));
        Button exJ = new Button(tr("ui.btn.exportJson"));
        exJ.setOnAction(e -> save("gains_tvc.json", "JSON", "*.json", vm::exportJson));
        Button exC = new Button(tr("ui.btn.exportCsv"));
        exC.setOnAction(e -> save(tr("ui.file.csvName"), "CSV", "*.csv", vm::exportCsv));
        VBox actions = new VBox(6, tune, sim, new HBox(6, stop, exH, exJ, exC));
        actions.setPadding(new Insets(8));

        VBox content = new VBox(4, langBox,
                pane(tr("ui.sec.rocket"), rocketBox, true),
                pane(tr("ui.sec.motor"), motorBoxV, true),
                pane(tr("ui.sec.actuators"), actBox, true),
                pane(tr("ui.sec.env"), env, false),
                pane(tr("ui.sec.tuner"), tun, false),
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
        d.setHeaderText(tr("ui.cfg.tcChoose"));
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
