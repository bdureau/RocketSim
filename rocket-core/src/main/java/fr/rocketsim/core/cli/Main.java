package fr.rocketsim.core.cli;

import fr.rocketsim.core.RocketSimProject;
import fr.rocketsim.core.actuator.ActiveFinConfig;
import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.control.AutoTuner;
import fr.rocketsim.core.control.GainPoint;
import fr.rocketsim.core.control.TunerConfig;
import fr.rocketsim.core.export.GainExporter;
import fr.rocketsim.core.io.RocketLoader;
import fr.rocketsim.core.mass.MassProperties;
import fr.rocketsim.core.motor.Motor;
import fr.rocketsim.core.rocket.DemoRockets;
import fr.rocketsim.core.rocket.Rocket;
import fr.rocketsim.core.sim.FlightEvent;
import fr.rocketsim.core.sim.SimulationResult;
import fr.rocketsim.core.sim.Vehicle;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Interface en ligne de commande (étape 1 de la feuille de route + pipeline complet).
 * <pre>
 * java -jar rocket-core.jar --rocket fusee.ork --motor F10 --mode TVC \
 *      --wind 3 --export-h gains.h --export-json gains.json --csv vol.csv
 * </pre>
 */
public final class Main {

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.FRANCE);
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        Map<String, String> a = parseArgs(args);
        if (a.containsKey("help") || a.containsKey("h")) {
            usage(out);
            return;
        }
        RocketSimProject p = new RocketSimProject();
        if (a.containsKey("list-motors")) {
            for (Motor m : p.getMotorDatabase().getAll()) out.println("  " + m);
            return;
        }

        // ---------------- fusée
        Rocket rocket = a.containsKey("rocket") ? RocketLoader.load(new File(a.get("rocket"))) : DemoRockets.tvcNoFins();
        p.setRocket(rocket);

        // ---------------- moteur
        String motorArg = a.getOrDefault("motor", rocket.getMotorDesignationHint() != null
                ? rocket.getMotorDesignationHint() : "F10");
        Motor motor;
        File mf = new File(motorArg);
        if (mf.isFile()) motor = p.getMotorDatabase().importFile(mf).get(0);
        else motor = p.getMotorDatabase().find(motorArg)
                .orElseThrow(() -> new IllegalArgumentException("Moteur introuvable : " + motorArg + " (--list-motors)"));
        p.setMotor(motor);

        // ---------------- actionneurs et environnement
        p.setMode(ControlMode.valueOf(a.getOrDefault("mode", "TVC").toUpperCase(Locale.ROOT)));
        p.getTvc().maxDeflectionDeg = d(a, "tvc-max", p.getTvc().maxDeflectionDeg);
        p.getTvc().slewRateDegS = d(a, "slew", p.getTvc().slewRateDegS);
        p.getTvc().latencyS = d(a, "latency", p.getTvc().latencyS);
        p.getTvc().pivotX = d(a, "pivot", p.getTvc().pivotX);
        ActiveFinConfig f = p.getFins();
        f.leadingEdgeX = d(a, "fin-x", rocket.getLength() - 0.06);
        f.rootChord = d(a, "fin-root", f.rootChord);
        f.tipChord = d(a, "fin-tip", f.tipChord);
        f.span = d(a, "fin-span", f.span);
        f.maxDeflectionDeg = d(a, "fin-max", f.maxDeflectionDeg);
        p.getSimConfig().windSpeed = d(a, "wind", 0);
        p.getSimConfig().turbulenceSigma = d(a, "turbulence", 0);
        p.getSimConfig().railLength = d(a, "rail", p.getSimConfig().railLength);
        p.getSimConfig().railAngleDeg = d(a, "rail-angle", 0);
        p.getSimConfig().tipOffRateDegS = d(a, "tipoff", p.getSimConfig().tipOffRateDegS);
        p.getSimConfig().controlRateHz = d(a, "rate", p.getSimConfig().controlRateHz);
        p.getSimConfig().scheduleByVelocity = a.containsKey("by-velocity");
        p.getSimConfig().stopAtApogee = a.containsKey("stop-apogee");
        if (a.getOrDefault("tuner", "LQR").toUpperCase(Locale.ROOT).startsWith("POLE"))
            p.getTunerConfig().method = TunerConfig.Method.POLE_PLACEMENT;
        p.setRollAsymmetryCl0(d(a, "roll-asym", p.getRollAsymmetryCl0()));
        if (a.containsKey("mass")) {
            // --mass 0.1@0.12[,0.05@0.4] : masses additionnelles (kg @ position m depuis la pointe)
            for (String part : a.get("mass").split(",")) {
                String[] kv = part.split("@");
                p.addExtraMass("Masse CLI", Double.parseDouble(kv[0]), Double.parseDouble(kv[1]), 0.02);
            }
        }
        p.invalidate();

        // ---------------- Étape 1 : affichage console
        Vehicle v = p.buildVehicle();
        out.println("═══════════════════════════════════════════════════════════════════");
        out.println(" RocketSim 6-DOF — simulateur TVC / gouvernes actives");
        out.println("═══════════════════════════════════════════════════════════════════");
        out.print(rocket.describe());
        out.println();
        out.println("Moteur : " + motor);
        if (motor.isApproximate())
            out.println("  ⚠ Courbe embarquée approximative : importez le .eng officiel (thrustcurve.org) pour un vol réel.");
        out.println();
        MassProperties m0 = v.getMassModel().at(0), m1 = v.getMassModel().at(motor.getBurnTime());
        double cp = v.getAeroModel().coefficients(0, 0.1).xcpAlpha0();
        double dref = v.getAeroModel().getRefDiameter();
        out.printf("Masse     : %.1f g au décollage, %.1f g après combustion%n", m0.mass() * 1000, m1.mass() * 1000);
        out.printf("CG        : %.1f mm → %.1f mm depuis la pointe%n", m0.cgX() * 1000, m1.cgX() * 1000);
        out.printf("CP (M0.1) : %.1f mm depuis la pointe%n", cp * 1000);
        out.printf("Marge statique : %.2f → %.2f calibres%s%n", (cp - m0.cgX()) / dref, (cp - m1.cgX()) / dref,
                cp < m0.cgX() ? "  (INSTABLE : CP devant le CG)" : "");
        out.printf("Inerties  : Ixx = %.3e, Iyy = Izz = %.3e kg.m² (décollage)%n", m0.ixx(), m0.iyy());
        out.printf("TVC       : pivot à %.1f mm, bras de levier %.1f mm, ±%.1f°, %.0f°/s, latence %.0f ms%n",
                v.pivotX() * 1000, v.tvcLever(0) * 1000, p.getTvc().maxDeflectionDeg, p.getTvc().slewRateDegS,
                p.getTvc().latencyS * 1000);
        out.println("Contributions aérodynamiques (Barrowman) :");
        out.print(v.getAeroModel().describe(0.1));
        out.println();
        out.println("Courbe de poussée :");
        double[] t = motor.getTimePoints();
        for (int i = 0; i < t.length; i += Math.max(1, t.length / 12))
            out.printf("  t = %6.2f s   F = %6.2f N   m_prop = %6.1f g%n", t[i], motor.thrust(t[i]),
                    motor.propellantRemaining(t[i]) * 1000);
        out.println();

        // ---------------- Module 4 : auto-tuner
        AutoTuner.Result tr = p.tune();
        out.println("Synthèse des gains (" + p.getTunerConfig().method + ", mode " + p.getMode() + ") :");
        out.println("   t(s)   V(m/s)   q(Pa)    F(N)     a(1/s²)  b(1/s²)    Kp      Ki      Kd     PM(°)  note");
        for (GainPoint g : tr.schedule().getPoints()) {
            boolean nearBurnout = Math.abs(g.t() - tr.burnoutTime()) < 0.25;
            if (Math.round(g.t() * 10) % 5 != 0 && !nearBurnout) continue;
            out.printf("  %5.2f  %7.1f  %7.0f  %6.2f  %8.3f  %8.2f  %6.3f  %6.3f  %6.3f  %6.1f  %s%n",
                    g.t(), g.velocity(), g.dynPressure(), g.thrust(), g.a(), g.b(), g.kp(), g.ki(), g.kd(),
                    g.phaseMarginDeg(), g.note());
        }
        out.printf("Apogée nominale (vertical, 1-DDL) : %.1f m à t = %.2f s%n", tr.nominalApogee(), tr.nominalApogeeTime());
        double t0c = tr.schedule().firstControllableTime();
        if (Double.isNaN(t0c)) out.println("Fenêtre de contrôle garanti : aucune");
        else out.printf("Fenêtre de contrôle garanti : %.2f s → %.2f s%n", t0c, tr.lastControllableTime());
        out.println();

        // ---------------- Module 5 : simulation 6-DDL
        SimulationResult r = p.simulate(null);
        out.println("Événements :");
        for (FlightEvent e : r.events) out.println("  " + e);
        out.println();
        out.print(r.summary());

        // ---------------- exports
        if (a.containsKey("export-h")) write(a.get("export-h"), GainExporter.toHeader(tr.schedule(), p.getVehicle()), out);
        if (a.containsKey("export-json")) write(a.get("export-json"), GainExporter.toJson(tr.schedule(), p.getVehicle()), out);
        if (a.containsKey("csv")) write(a.get("csv"), GainExporter.telemetryCsv(r), out);
    }

    private static void write(String path, String content, PrintStream out) throws IOException {
        Files.writeString(new File(path).toPath(), content, StandardCharsets.UTF_8);
        out.println("→ écrit : " + path);
    }

    private static double d(Map<String, String> a, String k, double def) {
        String v = a.get(k);
        return v == null ? def : Double.parseDouble(v.replace(',', '.'));
    }

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            String s = args[i];
            if (!s.startsWith("-")) continue;
            String k = s.replaceFirst("^-+", "");
            String v = i + 1 < args.length && !args[i + 1].startsWith("--") ? args[++i] : "true";
            m.put(k, v);
        }
        return m;
    }

    private static void usage(PrintStream out) {
        out.println("""
                Usage : java -jar rocket-core.jar [options]
                  --rocket <fichier.ork|.rkt>   fusée (défaut : démo TVC sans ailerons)
                  --motor <nom|fichier.eng|.rse> moteur (défaut : moteur du .ork ou F10)
                  --list-motors                 liste la base embarquée
                  --mode TVC|FINS|HYBRID|NONE   mode de contrôle
                  --tvc-max <deg> --slew <deg/s> --latency <s> --pivot <m depuis la pointe>
                  --fin-x <m> --fin-root <m> --fin-tip <m> --fin-span <m> --fin-max <deg>
                  --wind <m/s> --turbulence <m/s> --rail <m> --rail-angle <deg> --rate <Hz>
                  --tuner LQR|POLE  --by-velocity  --stop-apogee  --roll-asym <Cl0>  --tipoff <deg/s>
                  --mass <kg>@<x m>[,<kg>@<x m>]  masses additionnelles (lest, avionique...)
                  --export-h gains.h  --export-json gains.json  --csv telemetrie.csv
                """);
    }

    @SuppressWarnings("unused")
    private static List<String> keys() { return List.of(); }
}
