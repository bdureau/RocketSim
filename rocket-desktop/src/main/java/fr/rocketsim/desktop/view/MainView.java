package fr.rocketsim.desktop.view;

import fr.rocketsim.core.sim.SimulationResult;
import fr.rocketsim.core.sim.TelemetryFrame;
import fr.rocketsim.desktop.viewmodel.MainViewModel;
import javafx.animation.AnimationTimer;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Slider;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Fenêtre principale : configuration à gauche, onglets Vol 3D / Télémétrie /
 * Gains / Rapport, barre de lecture synchronisant la vue 3D et les graphiques.
 */
public final class MainView extends BorderPane {
    private final MainViewModel vm;
    private final Rocket3DView view3d = new Rocket3DView();
    private final TelemetryDashboard dashboard = new TelemetryDashboard();
    private final GainsView gains = new GainsView();
    private final Slider timeline = new Slider(0, 1, 0);
    private final Label timeLabel = new Label("t = 0.00 s");
    private boolean playing;
    private double speed = 1.0;
    private double playT;

    public MainView(MainViewModel vm, Stage stage) {
        this.vm = vm;
        ConfigPanel config = new ConfigPanel(vm, stage);

        // ---------------- onglet vol 3D + mini télémétrie
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        SplitPane flight = new SplitPane(view3d, new TelemetrySidePanel());
        flight.setDividerPositions(0.72);
        Tab t3d = new Tab("Vol 3D", flight);
        Tab tTel = new Tab("Télémétrie", dashboard);
        Tab tGains = new Tab("Gains (auto-tuner)", gains);
        TextArea report = new TextArea();
        report.setEditable(false);
        report.getStyleClass().add("mono");
        report.textProperty().bind(vm.report);
        Tab tRep = new Tab("Rapport", report);
        tabs.getTabs().addAll(t3d, tTel, tGains, tRep);
        // -Drocketsim.tab=N : onglet affiché au démarrage ; -Drocketsim.seek=t : position de lecture
        tabs.getSelectionModel().select(Integer.getInteger("rocketsim.tab", 0));
        final double seek = Double.parseDouble(System.getProperty("rocketsim.seek", "-1"));

        // ---------------- barre de lecture
        Button play = new Button("▶");
        play.setOnAction(e -> {
            playing = !playing;
            play.setText(playing ? "❚❚" : "▶");
            if (playing && timeline.getValue() >= timeline.getMax()) timeline.setValue(0);
            playT = currentFrameTime();
        });
        ComboBox<String> spd = new ComboBox<>();
        spd.getItems().addAll("x0.25", "x0.5", "x1", "x2", "x5");
        spd.setValue("x1");
        spd.valueProperty().addListener((o, a, b) -> speed = Double.parseDouble(b.substring(1)));
        Button toBurnout = new Button("→ Burnout");
        toBurnout.setOnAction(e -> seekEvent(true));
        Button toInstab = new Button("→ Instabilité");
        toInstab.setOnAction(e -> seekEvent(false));
        HBox.setHgrow(timeline, Priority.ALWAYS);
        timeline.valueProperty().addListener((o, a, b) -> showIndex(b.intValue()));
        ProgressBar progress = new ProgressBar();
        progress.progressProperty().bind(vm.progress);
        progress.visibleProperty().bind(vm.busy);
        Label status = new Label();
        status.textProperty().bind(vm.status);
        status.getStyleClass().add("status");
        HBox player = new HBox(8, play, spd, timeline, timeLabel, toBurnout, toInstab);
        player.setAlignment(Pos.CENTER_LEFT);
        player.setPadding(new Insets(6));
        HBox statusBar = new HBox(10, progress, status);
        statusBar.setPadding(new Insets(4, 8, 6, 8));
        statusBar.setAlignment(Pos.CENTER_LEFT);

        BorderPane center = new BorderPane(tabs);
        center.setBottom(new VBox(player, statusBar));
        SplitPane split = new SplitPane(config, center);
        split.setDividerPositions(0.25);
        setCenter(split);

        // ---------------- liaisons ViewModel -> vues
        vm.rocket.addListener((o, a, b) -> rebuild3d());
        vm.motor.addListener((o, a, b) -> rebuild3d());
        vm.tuning.addListener((o, a, b) -> {
            gains.setResult(b);
            rebuild3d();
        });
        vm.liveFrame.addListener((o, a, f) -> view3d.show(f));
        vm.frames.addListener((ListChangeListener<TelemetryFrame>) c -> {
            int n = vm.frames.size();
            timeline.setMax(Math.max(1, n - 1));
            timeline.setValue(0);
            SimulationResult r = vm.result.get();
            dashboard.setData(vm.frames, r, vm.getProject().getTvc().maxDeflectionDeg);
            if (n > 0) showIndex(0);
            if (n > 0 && seek >= 0) timeline.setValue(indexForTime(seek));
        });
        vm.result.addListener((o, a, r) ->
                dashboard.setData(vm.frames, r, vm.getProject().getTvc().maxDeflectionDeg));

        new AnimationTimer() {
            long last = -1;

            @Override
            public void handle(long now) {
                if (last < 0) { last = now; return; }
                double dt = (now - last) / 1e9;
                last = now;
                if (!playing || vm.frames.isEmpty()) return;
                playT += dt * speed;
                int idx = indexForTime(playT);
                timeline.setValue(idx);
                if (idx >= vm.frames.size() - 1) playing = false;
            }
        }.start();
    }

    private void rebuild3d() {
        try {
            view3d.setVehicle(vm.getProject().getVehicle() != null ? vm.getProject().getVehicle()
                    : vm.getProject().buildVehicle());
        } catch (Exception ignored) {
            view3d.setVehicle(null);
        }
    }

    private double currentFrameTime() {
        int i = (int) timeline.getValue();
        return i < vm.frames.size() ? vm.frames.get(i).t() : 0;
    }

    private int indexForTime(double t) {
        int lo = 0, hi = vm.frames.size() - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (vm.frames.get(mid).t() < t) lo = mid + 1; else hi = mid;
        }
        return lo;
    }

    private void showIndex(int i) {
        if (i < 0 || i >= vm.frames.size()) return;
        TelemetryFrame f = vm.frames.get(i);
        view3d.show(f);
        dashboard.setCursor(f.t());
        timeLabel.setText(String.format("t = %6.2f s", f.t()));
        side.update(f);
    }

    private void seekEvent(boolean burnout) {
        SimulationResult r = vm.result.get();
        if (r == null) return;
        double t = burnout ? r.burnoutTime : r.instabilityTime;
        if (Double.isNaN(t)) return;
        timeline.setValue(indexForTime(t));
        playT = t;
    }

    private TelemetrySidePanel side;

    /** Panneau latéral : valeurs instantanées détaillées. */
    private final class TelemetrySidePanel extends VBox {
        private final Label text = new Label();

        TelemetrySidePanel() {
            side = this;
            text.getStyleClass().add("mono");
            text.setWrapText(true);
            getChildren().add(text);
            setPadding(new Insets(8));
            setMinWidth(220);
        }

        void update(TelemetryFrame f) {
            text.setText(String.format(
                    "Phase : %s%n%nPosition (m)%n  E %8.1f%n  N %8.1f%n  z %8.1f%n%nVitesse (m/s)%n  |V| air %6.1f%n  v_z %8.1f%n" +
                            "%nMach %.3f%nq = %.0f Pa%nα = %.2f°%n%nAttitude (°)%n  Tangage %7.2f%n  Lacet   %7.2f%n" +
                            "  Roulis  %7.1f%n  Inclin. %7.2f%n%nω corps (°/s)%n  p %7.1f%n  q %7.1f%n  r %7.1f%n" +
                            "%nTVC cmd %+.2f° / %+.2f°%nTVC réel %+.2f° / %+.2f°%nGouvernes %+.1f %+.1f %+.1f %+.1f%n" +
                            "%nPoussée %.2f N%nMasse %.1f g%nCG %.1f mm  CP %.1f mm%nMarge %.2f cal%nCd %.3f%n" +
                            "%nGains Kp %.4f%n      Ki %.4f%n      Kd %.4f",
                    f.phase(), f.position().x, f.position().y, f.position().z, f.airspeed(), f.verticalSpeed(),
                    f.mach(), f.dynamicPressure(), f.alphaDeg(), f.pitchDeg(), f.yawDeg(), f.rollDeg(), f.tiltDeg(),
                    Math.toDegrees(f.angularRate().x), Math.toDegrees(f.angularRate().y), Math.toDegrees(f.angularRate().z),
                    f.tvcCmdPitchDeg(), f.tvcCmdYawDeg(), f.tvcPitchDeg(), f.tvcYawDeg(),
                    f.finDeflectionDeg()[0], f.finDeflectionDeg()[1], f.finDeflectionDeg()[2], f.finDeflectionDeg()[3],
                    f.thrust(), f.mass() * 1000, f.cgX() * 1000, f.cpX() * 1000, f.staticMarginCal(), f.cd(),
                    f.kp(), f.ki(), f.kd()));
        }
    }
}
