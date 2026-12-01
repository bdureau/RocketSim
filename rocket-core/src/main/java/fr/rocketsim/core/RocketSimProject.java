package fr.rocketsim.core;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.actuator.ActiveFinConfig;
import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.actuator.TvcConfig;
import fr.rocketsim.core.control.AutoTuner;
import fr.rocketsim.core.control.TunerConfig;
import fr.rocketsim.core.motor.Motor;
import fr.rocketsim.core.motor.MotorDatabase;
import fr.rocketsim.core.rocket.Rocket;
import fr.rocketsim.core.sim.SimulationConfig;
import fr.rocketsim.core.sim.SimulationResult;
import fr.rocketsim.core.sim.SixDofSimulator;
import fr.rocketsim.core.sim.TelemetryListener;
import fr.rocketsim.core.sim.Vehicle;

import java.util.ArrayList;
import java.util.List;

/**
 * Façade du moteur de calcul : regroupe fusée, moteur, actionneurs et
 * paramètres, et enchaîne synthèse des gains puis simulation.
 * Utilisée par la CLI, l'interface JavaFX et (phase 2) l'application Android.
 */
public final class RocketSimProject {
    private Rocket rocket;
    private Motor motor;
    private final MotorDatabase motorDb = new MotorDatabase();
    private ControlMode mode = ControlMode.TVC;
    private TvcConfig tvc = new TvcConfig();
    private ActiveFinConfig fins = new ActiveFinConfig();
    private SimulationConfig simConfig = new SimulationConfig();
    private TunerConfig tunerConfig = new TunerConfig();
    private double rollAsymmetryCl0 = 2e-5;
    private double motorRollArm = 1e-5;
    private double cdMultiplier = 1.0;
    private final List<double[]> extraMasses = new ArrayList<>();   // {masse, x, longueur}
    private final List<String> extraMassNames = new ArrayList<>();

    private Vehicle vehicle;
    private AutoTuner.Result tuning;

    /** Construit le véhicule avec la configuration courante. */
    public Vehicle buildVehicle() {
        if (rocket == null) throw new IllegalStateException(tr("err.noRocket"));
        if (motor == null) throw new IllegalStateException(tr("err.noMotor"));
        Vehicle v = new Vehicle(rocket, motor)
                .setMode(mode).setTvc(tvc).setFins(fins)
                .setRollAsymmetryCl0(rollAsymmetryCl0).setMotorRollArm(motorRollArm).setCdMultiplier(cdMultiplier);
        for (int i = 0; i < extraMasses.size(); i++) {
            double[] m = extraMasses.get(i);
            v.addExtraMass(extraMassNames.get(i), m[0], m[1], m[2]);
        }
        vehicle = v.build();
        return vehicle;
    }

    /** Synthèse automatique des gains (module 4). */
    public AutoTuner.Result tune() {
        buildVehicle();
        tuning = new AutoTuner(vehicle, tunerConfig, simConfig).tune();
        return tuning;
    }

    /** Simulation 6-DDL (module 5) avec les gains courants (synthétisés si nécessaire). */
    public SimulationResult simulate(TelemetryListener listener) {
        if (tuning == null || vehicle == null) tune();
        SixDofSimulator sim = new SixDofSimulator(vehicle, tuning.schedule(), simConfig);
        if (listener != null) sim.addListener(listener);
        SimulationResult r = sim.run();
        r.warnings.addAll(0, tuning.warnings());
        return r;
    }

    /** Crée un simulateur prêt à l'emploi (permet l'annulation depuis l'UI). */
    public SixDofSimulator createSimulator() {
        if (tuning == null || vehicle == null) tune();
        return new SixDofSimulator(vehicle, tuning.schedule(), simConfig);
    }

    public void invalidate() { tuning = null; vehicle = null; }

    public void addExtraMass(String name, double mass, double x, double length) {
        extraMassNames.add(name);
        extraMasses.add(new double[]{mass, x, length});
        invalidate();
    }

    public void clearExtraMasses() {
        extraMasses.clear();
        extraMassNames.clear();
        invalidate();
    }

    // ---------------------------------------------------------------- accesseurs

    public Rocket getRocket() { return rocket; }
    public void setRocket(Rocket r) { rocket = r; invalidate(); }
    public Motor getMotor() { return motor; }
    public void setMotor(Motor m) { motor = m; invalidate(); }
    public MotorDatabase getMotorDatabase() { return motorDb; }
    public ControlMode getMode() { return mode; }
    public void setMode(ControlMode m) { mode = m; invalidate(); }
    public TvcConfig getTvc() { return tvc; }
    public void setTvc(TvcConfig t) { tvc = t; invalidate(); }
    public ActiveFinConfig getFins() { return fins; }
    public void setFins(ActiveFinConfig f) { fins = f; invalidate(); }
    public SimulationConfig getSimConfig() { return simConfig; }
    public void setSimConfig(SimulationConfig c) { simConfig = c; invalidate(); }
    public TunerConfig getTunerConfig() { return tunerConfig; }
    public void setTunerConfig(TunerConfig c) { tunerConfig = c; invalidate(); }
    public double getRollAsymmetryCl0() { return rollAsymmetryCl0; }
    public void setRollAsymmetryCl0(double v) { rollAsymmetryCl0 = v; invalidate(); }
    public double getMotorRollArm() { return motorRollArm; }
    public void setMotorRollArm(double v) { motorRollArm = v; invalidate(); }
    public double getCdMultiplier() { return cdMultiplier; }
    public void setCdMultiplier(double v) { cdMultiplier = v; invalidate(); }
    public Vehicle getVehicle() { return vehicle; }
    public AutoTuner.Result getTuning() { return tuning; }
}
