package fr.rocketsim.desktop.viewmodel;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.RocketSimProject;
import fr.rocketsim.core.control.AutoTuner;
import fr.rocketsim.core.export.GainExporter;
import fr.rocketsim.core.i18n.I18n;
import fr.rocketsim.core.io.RocketLoader;
import fr.rocketsim.core.mass.MassProperties;
import fr.rocketsim.core.motor.Motor;
import fr.rocketsim.core.motor.ThrustCurveClient;
import fr.rocketsim.core.rocket.DemoRockets;
import fr.rocketsim.core.rocket.Rocket;
import fr.rocketsim.core.sim.FlightEvent;
import fr.rocketsim.core.sim.SimulationResult;
import fr.rocketsim.core.sim.SixDofSimulator;
import fr.rocketsim.core.sim.TelemetryFrame;
import fr.rocketsim.core.sim.TelemetryListener;
import fr.rocketsim.core.sim.Vehicle;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * ViewModel (MVVM): exposes the project state as observable JavaFX properties.
 * The computation engine (rocket-core) knows nothing about JavaFX: it emits
 * {@link TelemetryFrame} objects that this ViewModel relays to the UI thread.
 */
public final class MainViewModel {
    private final RocketSimProject project = new RocketSimProject();

    public final ObjectProperty<Rocket> rocket = new SimpleObjectProperty<>();
    public final ObjectProperty<Motor> motor = new SimpleObjectProperty<>();
    public final ObservableList<Motor> motors = FXCollections.observableArrayList();
    public final ObjectProperty<AutoTuner.Result> tuning = new SimpleObjectProperty<>();
    public final ObjectProperty<SimulationResult> result = new SimpleObjectProperty<>();
    /** Complete telemetry of the last flight (filled at the end of the simulation). */
    public final ObservableList<TelemetryFrame> frames = FXCollections.observableArrayList();
    /** Last frame received live during the computation. */
    public final ObjectProperty<TelemetryFrame> liveFrame = new SimpleObjectProperty<>();
    public final IntegerIndex playhead = new IntegerIndex();
    public final StringProperty status = new SimpleStringProperty("");
    public final StringProperty rocketInfo = new SimpleStringProperty("");
    public final StringProperty report = new SimpleStringProperty("");
    public final BooleanProperty busy = new SimpleBooleanProperty(false);
    public final DoubleProperty progress = new SimpleDoubleProperty(0);
    /**
     * Language requested by the user: "auto" (language of the computer) or ISO code (en, fr, es, de, it).
     * The application listens to this property to rebuild the interface.
     */
    public final StringProperty languageChoice = new SimpleStringProperty("auto");

    private volatile SixDofSimulator running;
    /** true while the displayed rocket is the demonstration rocket (renamed on language change). */
    private boolean demoLoaded;

    public MainViewModel() {
        motors.setAll(project.getMotorDatabase().getAll());
        project.getSimConfig().windSpeed = 2.0;   // default value of the interface
    }

    /**
     * Restores the state of an existing ViewModel after a language change:
     * same settings, results recomputed to be displayed in the new language.
     */
    public static MainViewModel after(MainViewModel old) {
        MainViewModel vm = new MainViewModel();
        RocketSimProject src = old.project;
        RocketSimProject dst = vm.project;
        dst.setMotor(src.getMotor());
        dst.setMode(src.getMode());
        dst.setTvc(src.getTvc());
        dst.setFins(src.getFins());
        dst.setSimConfig(src.getSimConfig());
        dst.setTunerConfig(src.getTunerConfig());
        dst.setRollAsymmetryCl0(src.getRollAsymmetryCl0());
        dst.setMotorRollArm(src.getMotorRollArm());
        dst.setCdMultiplier(src.getCdMultiplier());
        vm.motors.setAll(src.getMotorDatabase().getAll());
        for (Motor m : src.getMotorDatabase().getAll()) dst.getMotorDatabase().addMotor(m);
        vm.demoLoaded = old.demoLoaded;
        Rocket r = old.demoLoaded ? DemoRockets.tvcNoFins() : src.getRocket();
        dst.setRocket(r);
        vm.rocket.set(r);
        vm.motor.set(src.getMotor());
        vm.refreshInfo();
        vm.status.set(tr("ui.status.language", I18n.nativeName(I18n.getLocale())));
        if (old.result.get() != null) vm.runSimulation();
        else if (old.tuning.get() != null) vm.runTune();
        return vm;
    }

    public RocketSimProject getProject() { return project; }

    // ---------------------------------------------------------------- chargement

    public void loadDemo() {
        setRocket(DemoRockets.tvcNoFins());
        demoLoaded = true;
        selectMotorByName("F10");
        status.set(tr("ui.status.demo"));
    }

    public void loadRocket(File f) {
        try {
            Rocket r = RocketLoader.load(f);
            setRocket(r);
            demoLoaded = false;
            if (r.getMotorDesignationHint() != null) selectMotorByName(r.getMotorDesignationHint());
            status.set(tr("ui.status.rocketImported", f.getName()));
        } catch (Exception e) {
            status.set(tr("ui.status.importError", e.getMessage()));
        }
    }

    private void setRocket(Rocket r) {
        project.setRocket(r);
        // Default fins: 6 cm ahead of the aft end of the rocket
        project.getFins().leadingEdgeX = Math.max(0.05, r.getLength() - 0.06);
        rocket.set(r);
        clearResults();
        refreshInfo();
    }

    public void selectMotorByName(String name) {
        project.getMotorDatabase().find(name).ifPresent(this::setMotor);
    }

    public void setMotor(Motor m) {
        if (m == null) return;
        project.setMotor(m);
        motor.set(m);
        clearResults();
        refreshInfo();
    }

    public void importMotor(File f) {
        try {
            List<Motor> list = project.getMotorDatabase().importFile(f);
            motors.setAll(project.getMotorDatabase().getAll());
            setMotor(list.get(0));
            status.set(tr("ui.status.motorsImported", list.size(), f.getName()));
        } catch (Exception e) {
            status.set(tr("ui.status.motorError", e.getMessage()));
        }
    }

    /** thrustcurve.org search (background thread). */
    public void searchThrustCurve(String name, double diameterMm, Consumer<List<ThrustCurveClient.SearchHit>> onResult) {
        busy.set(true);
        status.set(tr("ui.status.tcSearching"));
        Thread th = new Thread(() -> {
            try {
                List<ThrustCurveClient.SearchHit> hits = new ThrustCurveClient().search(name, null, diameterMm, 0);
                Platform.runLater(() -> {
                    busy.set(false);
                    status.set(tr("ui.status.tcResults", hits.size()));
                    onResult.accept(hits);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    busy.set(false);
                    status.set(tr("ui.status.tcUnreachable", e.getMessage()));
                });
            }
        }, "thrustcurve-search");
        th.setDaemon(true);
        th.start();
    }

    public void downloadThrustCurve(ThrustCurveClient.SearchHit hit) {
        busy.set(true);
        Thread th = new Thread(() -> {
            try {
                List<Motor> m = new ThrustCurveClient().download(hit.motorId());
                Platform.runLater(() -> {
                    busy.set(false);
                    m.forEach(project.getMotorDatabase()::addMotor);
                    motors.setAll(project.getMotorDatabase().getAll());
                    setMotor(m.get(0));
                    status.set(tr("ui.status.tcDownloaded", m.get(0).getDisplayName()));
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    busy.set(false);
                    status.set(tr("ui.status.tcDownloadError", e.getMessage()));
                });
            }
        }, "thrustcurve-download");
        th.setDaemon(true);
        th.start();
    }

    // ---------------------------------------------------------------- calculs

    /** Must be called after any parameter change. */
    public void configChanged() {
        project.invalidate();
        refreshInfo();
    }

    public void refreshInfo() {
        if (project.getRocket() == null || project.getMotor() == null) return;
        try {
            Vehicle v = project.buildVehicle();
            Motor m = project.getMotor();
            MassProperties m0 = v.getMassModel().at(0), m1 = v.getMassModel().at(m.getBurnTime());
            double cp = v.getAeroModel().coefficients(0, 0.1).xcpAlpha0();
            double d = v.getAeroModel().getRefDiameter();
            rocketInfo.set(tr("ui.info.rocket",
                    project.getRocket().getName(), project.getRocket().getLength() * 1000, d * 1000,
                    m0.mass() * 1000, m1.mass() * 1000, m0.cgX() * 1000, m1.cgX() * 1000, cp * 1000,
                    (cp - m0.cgX()) / d, (cp - m1.cgX()) / d, cp < m0.cgX() ? tr("ui.info.unstable") : "",
                    m0.iyy(), m0.ixx(), v.tvcLever(0) * 1000, m.toString()));
        } catch (Exception e) {
            rocketInfo.set(tr("ui.info.invalid", e.getMessage()));
        }
    }

    public void runTune() {
        if (busy.get()) return;
        busy.set(true);
        status.set(tr("ui.status.tuning"));
        Thread th = new Thread(() -> {
            try {
                AutoTuner.Result r = project.tune();
                Platform.runLater(() -> {
                    tuning.set(r);
                    busy.set(false);
                    status.set(tr("ui.status.tuned",
                            r.schedule().getPoints().size(), r.schedule().firstControllableTime(), r.lastControllableTime()));
                    report.set(buildReport(r, null));
                });
            } catch (Exception e) {
                fail(e);
            }
        }, "autotuner");
        th.setDaemon(true);
        th.start();
    }

    public void runSimulation() {
        if (busy.get()) return;
        busy.set(true);
        progress.set(0);
        status.set(tr("ui.status.simulating"));
        frames.clear();
        Thread th = new Thread(() -> {
            try {
                AutoTuner.Result tun = project.getTuning() != null && project.getVehicle() != null
                        ? project.getTuning() : project.tune();
                SixDofSimulator sim = project.createSimulator();
                running = sim;
                List<TelemetryFrame> buffer = new ArrayList<>();
                final double estDuration = Math.max(5, tun.nominalApogeeTime() * 2.2);
                sim.addListener(new TelemetryListener() {
                    int n;

                    @Override
                    public void onFrame(TelemetryFrame f) {
                        buffer.add(f);
                        if (++n % 25 == 0) Platform.runLater(() -> {
                            liveFrame.set(f);
                            progress.set(Math.min(1, f.t() / estDuration));
                        });
                    }

                    @Override
                    public void onEvent(FlightEvent e) {
                        Platform.runLater(() -> status.set(tr("ui.status.event", e.type().label(), e.t())));
                    }
                });
                SimulationResult res = sim.run();
                res.warnings.addAll(0, tun.warnings());
                Platform.runLater(() -> {
                    running = null;
                    tuning.set(tun);
                    frames.setAll(buffer);
                    result.set(res);
                    playhead.set(0);
                    progress.set(1);
                    busy.set(false);
                    report.set(buildReport(tun, res));
                    status.set(res.isStableFlight()
                            ? tr("ui.status.stable", res.apogee)
                            : tr("ui.status.unstable",
                            res.instabilityTime, res.instabilityAltitude, res.apogee));
                });
            } catch (Exception e) {
                fail(e);
            }
        }, "simulation");
        th.setDaemon(true);
        th.start();
    }

    public void cancel() {
        SixDofSimulator s = running;
        if (s != null) s.cancel();
    }

    private void fail(Exception e) {
        e.printStackTrace();
        Platform.runLater(() -> {
            busy.set(false);
            status.set(tr("ui.status.error", e.getMessage()));
        });
    }

    private void clearResults() {
        tuning.set(null);
        result.set(null);
        frames.clear();
        report.set("");
    }

    private String buildReport(AutoTuner.Result tun, SimulationResult r) {
        StringBuilder sb = new StringBuilder();
        if (r != null) {
            sb.append("═══ ").append(tr("ui.rep.flight")).append(" ═══\n").append(r.summary()).append('\n');
            sb.append(tr("ui.rep.events")).append('\n');
            for (FlightEvent e : r.events) sb.append("  ").append(e).append('\n');
            sb.append('\n');
        }
        sb.append("═══ ").append(tr("ui.rep.control")).append(" ═══\n");
        sb.append(tr("ui.rep.method", project.getTunerConfig().method, project.getMode())).append('\n');
        sb.append(tr("ui.rep.nominal", tun.nominalApogee(), tun.nominalApogeeTime())).append('\n');
        sb.append(tr("ui.rep.window",
                tun.schedule().firstControllableTime(), tun.lastControllableTime(), tun.burnoutTime()));
        if (r == null) for (String w : tun.warnings()) sb.append("⚠ ").append(w).append('\n');
        sb.append("\n═══ ").append(tr("ui.rep.rocket")).append(" ═══\n").append(project.getRocket().describe());
        sb.append('\n').append(tr("ui.rep.aero")).append('\n').append(project.getVehicle().getAeroModel().describe(0.1));
        return sb.toString();
    }

    // ---------------------------------------------------------------- exports

    public void exportHeader(File f) { write(f, () -> GainExporter.toHeader(tuningOrTune().schedule(), project.getVehicle())); }

    public void exportJson(File f) { write(f, () -> GainExporter.toJson(tuningOrTune().schedule(), project.getVehicle())); }

    public void exportCsv(File f) {
        if (result.get() == null) { status.set(tr("ui.status.noSim")); return; }
        write(f, () -> GainExporter.telemetryCsv(result.get()));
    }

    private AutoTuner.Result tuningOrTune() {
        AutoTuner.Result r = project.getTuning();
        if (r == null || project.getVehicle() == null) {
            r = project.tune();
            tuning.set(r);
        }
        return r;
    }

    private interface Gen { String get() throws Exception; }

    private void write(File f, Gen g) {
        try {
            Files.writeString(f.toPath(), g.get(), StandardCharsets.UTF_8);
            status.set(tr("ui.status.exported", f.getAbsolutePath()));
        } catch (IOException e) {
            status.set(tr("ui.status.writeError", e.getMessage()));
        } catch (Exception e) {
            status.set(tr("ui.status.exportError", e.getMessage()));
        }
    }

    /** Playback index (displayed frame) shared by the 3D view and the charts. */
    public static final class IntegerIndex extends SimpleDoubleProperty {
        public int index() { return (int) Math.round(get()); }
    }
}
