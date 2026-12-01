package fr.rocketsim.desktop.viewmodel;

import fr.rocketsim.core.RocketSimProject;
import fr.rocketsim.core.control.AutoTuner;
import fr.rocketsim.core.export.GainExporter;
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
 * ViewModel (MVVM) : expose l'état du projet sous forme de propriétés JavaFX
 * observables. Le moteur de calcul (rocket-core) ne connaît pas JavaFX : il émet
 * des {@link TelemetryFrame} que ce ViewModel relaie sur le thread graphique.
 */
public final class MainViewModel {
    private final RocketSimProject project = new RocketSimProject();

    public final ObjectProperty<Rocket> rocket = new SimpleObjectProperty<>();
    public final ObjectProperty<Motor> motor = new SimpleObjectProperty<>();
    public final ObservableList<Motor> motors = FXCollections.observableArrayList();
    public final ObjectProperty<AutoTuner.Result> tuning = new SimpleObjectProperty<>();
    public final ObjectProperty<SimulationResult> result = new SimpleObjectProperty<>();
    /** Télémétrie complète du dernier vol (remplie à la fin de la simulation). */
    public final ObservableList<TelemetryFrame> frames = FXCollections.observableArrayList();
    /** Dernière trame reçue en direct pendant le calcul. */
    public final ObjectProperty<TelemetryFrame> liveFrame = new SimpleObjectProperty<>();
    public final IntegerIndex playhead = new IntegerIndex();
    public final StringProperty status = new SimpleStringProperty("Prêt");
    public final StringProperty rocketInfo = new SimpleStringProperty("");
    public final StringProperty report = new SimpleStringProperty("");
    public final BooleanProperty busy = new SimpleBooleanProperty(false);
    public final DoubleProperty progress = new SimpleDoubleProperty(0);

    private volatile SixDofSimulator running;

    public MainViewModel() {
        motors.setAll(project.getMotorDatabase().getAll());
    }

    public RocketSimProject getProject() { return project; }

    // ---------------------------------------------------------------- chargement

    public void loadDemo() {
        setRocket(DemoRockets.tvcNoFins());
        selectMotorByName("F10");
        status.set("Fusée de démonstration chargée (TVC sans ailerons, instable).");
    }

    public void loadRocket(File f) {
        try {
            Rocket r = RocketLoader.load(f);
            setRocket(r);
            if (r.getMotorDesignationHint() != null) selectMotorByName(r.getMotorDesignationHint());
            status.set("Fusée importée : " + f.getName());
        } catch (Exception e) {
            status.set("Erreur d'import : " + e.getMessage());
        }
    }

    private void setRocket(Rocket r) {
        project.setRocket(r);
        // Gouvernes par défaut : 6 cm avant l'arrière de la fusée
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
            status.set(list.size() + " moteur(s) importé(s) depuis " + f.getName());
        } catch (Exception e) {
            status.set("Erreur moteur : " + e.getMessage());
        }
    }

    /** Recherche thrustcurve.org (thread de fond). */
    public void searchThrustCurve(String name, double diameterMm, Consumer<List<ThrustCurveClient.SearchHit>> onResult) {
        busy.set(true);
        status.set("Recherche sur thrustcurve.org…");
        Thread th = new Thread(() -> {
            try {
                List<ThrustCurveClient.SearchHit> hits = new ThrustCurveClient().search(name, null, diameterMm, 0);
                Platform.runLater(() -> {
                    busy.set(false);
                    status.set(hits.size() + " résultat(s) thrustcurve.org");
                    onResult.accept(hits);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    busy.set(false);
                    status.set("thrustcurve.org inaccessible : " + e.getMessage());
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
                    status.set("Courbe officielle téléchargée : " + m.get(0).getDisplayName());
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    busy.set(false);
                    status.set("Téléchargement impossible : " + e.getMessage());
                });
            }
        }, "thrustcurve-download");
        th.setDaemon(true);
        th.start();
    }

    // ---------------------------------------------------------------- calculs

    /** Doit être appelé après toute modification de paramètres. */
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
            rocketInfo.set(String.format(
                    "%s%nL = %.0f mm   Ø = %.1f mm%nMasse : %.0f g → %.0f g%nCG : %.0f → %.0f mm   CP : %.0f mm%n" +
                            "Marge statique : %.2f → %.2f cal%s%nIyy : %.2e kg·m²   Ixx : %.2e kg·m²%n" +
                            "Bras de levier TVC : %.0f mm%n%s",
                    project.getRocket().getName(), project.getRocket().getLength() * 1000, d * 1000,
                    m0.mass() * 1000, m1.mass() * 1000, m0.cgX() * 1000, m1.cgX() * 1000, cp * 1000,
                    (cp - m0.cgX()) / d, (cp - m1.cgX()) / d, cp < m0.cgX() ? "  ⚠ INSTABLE" : "",
                    m0.iyy(), m0.ixx(), v.tvcLever(0) * 1000, m.toString()));
        } catch (Exception e) {
            rocketInfo.set("Configuration invalide : " + e.getMessage());
        }
    }

    public void runTune() {
        if (busy.get()) return;
        busy.set(true);
        status.set("Synthèse des gains…");
        Thread th = new Thread(() -> {
            try {
                AutoTuner.Result r = project.tune();
                Platform.runLater(() -> {
                    tuning.set(r);
                    busy.set(false);
                    status.set(String.format("Gains calculés : %d points, fenêtre de contrôle garanti %.2f → %.2f s",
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
        status.set("Simulation 6-DDL en cours…");
        frames.clear();
        Thread th = new Thread(() -> {
            try {
                AutoTuner.Result tr = project.getTuning() != null && project.getVehicle() != null
                        ? project.getTuning() : project.tune();
                SixDofSimulator sim = project.createSimulator();
                running = sim;
                List<TelemetryFrame> buffer = new ArrayList<>();
                final double estDuration = Math.max(5, tr.nominalApogeeTime() * 2.2);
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
                        Platform.runLater(() -> status.set(e.type().label + " à t = " + String.format("%.2f s", e.t())));
                    }
                });
                SimulationResult res = sim.run();
                res.warnings.addAll(0, tr.warnings());
                Platform.runLater(() -> {
                    running = null;
                    tuning.set(tr);
                    frames.setAll(buffer);
                    result.set(res);
                    playhead.set(0);
                    progress.set(1);
                    busy.set(false);
                    report.set(buildReport(tr, res));
                    status.set(res.isStableFlight()
                            ? String.format("Vol stable — apogée %.1f m", res.apogee)
                            : String.format("Perte de stabilité à t = %.3f s (z = %.1f m) — apogée %.1f m",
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
            status.set("Erreur : " + e.getMessage());
        });
    }

    private void clearResults() {
        tuning.set(null);
        result.set(null);
        frames.clear();
        report.set("");
    }

    private String buildReport(AutoTuner.Result tr, SimulationResult r) {
        StringBuilder sb = new StringBuilder();
        if (r != null) {
            sb.append("═══ RÉSULTATS DU VOL 6-DDL ═══\n").append(r.summary()).append('\n');
            sb.append("Événements :\n");
            for (FlightEvent e : r.events) sb.append("  ").append(e).append('\n');
            sb.append('\n');
        }
        sb.append("═══ SYNTHÈSE DE L'ASSERVISSEMENT ═══\n");
        sb.append(String.format("Méthode : %s, mode : %s%n", project.getTunerConfig().method, project.getMode()));
        sb.append(String.format("Apogée nominale (1-DDL vertical) : %.1f m à %.2f s%n", tr.nominalApogee(), tr.nominalApogeeTime()));
        sb.append(String.format("Fenêtre de contrôle garanti : %.2f → %.2f s (burnout %.2f s)%n",
                tr.schedule().firstControllableTime(), tr.lastControllableTime(), tr.burnoutTime()));
        if (r == null) for (String w : tr.warnings()) sb.append("⚠ ").append(w).append('\n');
        sb.append("\n═══ FUSÉE ═══\n").append(project.getRocket().describe());
        sb.append("\nContributions aérodynamiques :\n").append(project.getVehicle().getAeroModel().describe(0.1));
        return sb.toString();
    }

    // ---------------------------------------------------------------- exports

    public void exportHeader(File f) { write(f, () -> GainExporter.toHeader(tuningOrTune().schedule(), project.getVehicle())); }

    public void exportJson(File f) { write(f, () -> GainExporter.toJson(tuningOrTune().schedule(), project.getVehicle())); }

    public void exportCsv(File f) {
        if (result.get() == null) { status.set("Aucune simulation à exporter"); return; }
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
            status.set("Exporté : " + f.getAbsolutePath());
        } catch (IOException e) {
            status.set("Écriture impossible : " + e.getMessage());
        } catch (Exception e) {
            status.set("Export impossible : " + e.getMessage());
        }
    }

    /** Index de lecture (trame affichée) partagé par la vue 3D et les graphiques. */
    public static final class IntegerIndex extends SimpleDoubleProperty {
        public int index() { return (int) Math.round(get()); }
    }
}
