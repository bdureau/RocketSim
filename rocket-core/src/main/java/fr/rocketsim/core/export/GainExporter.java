package fr.rocketsim.core.export;

import fr.rocketsim.core.control.GainPoint;
import fr.rocketsim.core.control.GainSchedule;
import fr.rocketsim.core.io.MiniJson;
import fr.rocketsim.core.sim.SimulationResult;
import fr.rocketsim.core.sim.TelemetryFrame;
import fr.rocketsim.core.sim.Vehicle;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Export des tables de gains vers le firmware (en-tête C/C++ pour
 * Arduino / Teensy / ESP32 / STM32) ou JSON, et de la télémétrie en CSV.
 */
public final class GainExporter {
    private GainExporter() { }

    /** En-tête C/C++ autonome avec fonction d'interpolation inline. */
    public static String toHeader(GainSchedule s, Vehicle v) {
        List<GainPoint> p = s.getPoints();
        int n = p.size();
        boolean byVel = s.getIndex() == GainSchedule.Index.VELOCITY;
        StringBuilder sb = new StringBuilder();
        sb.append("/*\n * gains_tvc.h - Table de gains générée par RocketSim 6-DOF\n");
        sb.append(" * Date      : ").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append('\n');
        sb.append(" * Fusée     : ").append(v.getRocket().getName()).append('\n');
        sb.append(" * Moteur    : ").append(v.getMotor().getDisplayName()).append('\n');
        sb.append(" * Mode      : ").append(v.getMode()).append('\n');
        sb.append(" *\n * Loi de commande (par axe tangage / lacet) :\n");
        sb.append(" *     delta = KP*e + KI*integrale(e) - KD*gyro      [rad ou deg, rapport sans dimension]\n");
        sb.append(" *     e = angle à corriger (consigne 0 = verticale), gyro = vitesse angulaire du même axe\n");
        sb.append(" * Roulis (gouvernes) : delta_r = -(KP_ROLL*phi + KD_ROLL*p)\n");
        sb.append(" * Index de la table : ").append(byVel ? "vitesse air (m/s)" : "temps depuis l'allumage (s)").append('\n');
        sb.append(" * Les points CTRL_OK = 0 correspondent à une autorité insuffisante : verrouiller les actionneurs.\n */\n");
        sb.append("#ifndef ROCKETSIM_GAINS_H\n#define ROCKETSIM_GAINS_H\n\n");
        sb.append("#include <stdint.h>\n\n");
        sb.append(String.format(Locale.ROOT, "#define GAIN_TABLE_SIZE %d%n", n));
        sb.append(String.format(Locale.ROOT, "#define GAIN_SCHEDULE_BY_VELOCITY %d%n", byVel ? 1 : 0));
        sb.append(String.format(Locale.ROOT, "#define TVC_MAX_DEFLECTION_DEG %.2ff%n", v.getTvc().maxDeflectionDeg));
        sb.append(String.format(Locale.ROOT, "#define TVC_SLEW_RATE_DEG_S %.1ff%n", v.getTvc().slewRateDegS));
        sb.append(String.format(Locale.ROOT, "#define FIN_MAX_DEFLECTION_DEG %.2ff%n", v.getFins().maxDeflectionDeg));
        sb.append(String.format(Locale.ROOT, "#define MOTOR_BURN_TIME_S %.3ff%n", v.getMotor().getBurnTime()));
        sb.append(String.format(Locale.ROOT, "#define TVC_LEVER_ARM_M %.4ff  /* au décollage */%n", v.tvcLever(0)));
        sb.append('\n');
        array(sb, "GAIN_T", p, GainPoint::t, "%.3f");
        array(sb, "GAIN_V", p, GainPoint::velocity, "%.2f");
        array(sb, "KP_PITCH", p, GainPoint::kp, "%.5f");
        array(sb, "KI_PITCH", p, GainPoint::ki, "%.5f");
        array(sb, "KD_PITCH", p, GainPoint::kd, "%.5f");
        array(sb, "KP_ROLL", p, GainPoint::kpRoll, "%.5f");
        array(sb, "KD_ROLL", p, GainPoint::kdRoll, "%.5f");
        sb.append("static const uint8_t CTRL_OK[GAIN_TABLE_SIZE] = {");
        for (int i = 0; i < n; i++) sb.append(i == 0 ? "" : ", ").append(p.get(i).controllable() ? 1 : 0);
        sb.append("};\n\n");
        sb.append("""
                typedef struct { float kp, ki, kd, kp_roll, kd_roll; uint8_t ok; } GainSet;

                /* Interpolation linéaire dans la table (x = temps ou vitesse selon GAIN_SCHEDULE_BY_VELOCITY).
                   En indexation par vitesse, passer aussi le temps pour lever l'ambiguïté montée / descente. */
                static inline GainSet gains_lookup(float x) {
                    const float *X = GAIN_SCHEDULE_BY_VELOCITY ? GAIN_V : GAIN_T;
                    GainSet g;
                    int i = 0;
                    if (x <= X[0]) i = 0;
                    else if (x >= X[GAIN_TABLE_SIZE - 1]) i = GAIN_TABLE_SIZE - 2;
                    else while (i < GAIN_TABLE_SIZE - 2 && X[i + 1] < x) i++;
                    float span = X[i + 1] - X[i];
                    float u = span > 1e-6f ? (x - X[i]) / span : 0.0f;
                    if (u < 0.0f) u = 0.0f;
                    if (u > 1.0f) u = 1.0f;
                    g.kp      = KP_PITCH[i] + u * (KP_PITCH[i + 1] - KP_PITCH[i]);
                    g.ki      = KI_PITCH[i] + u * (KI_PITCH[i + 1] - KI_PITCH[i]);
                    g.kd      = KD_PITCH[i] + u * (KD_PITCH[i + 1] - KD_PITCH[i]);
                    g.kp_roll = KP_ROLL[i]  + u * (KP_ROLL[i + 1]  - KP_ROLL[i]);
                    g.kd_roll = KD_ROLL[i]  + u * (KD_ROLL[i + 1]  - KD_ROLL[i]);
                    g.ok      = (u < 0.5f) ? CTRL_OK[i] : CTRL_OK[i + 1];
                    return g;
                }

                #endif /* ROCKETSIM_GAINS_H */
                """);
        return sb.toString();
    }

    private static void array(StringBuilder sb, String name, List<GainPoint> p, ToDoubleFunction<GainPoint> f, String fmt) {
        sb.append("static const float ").append(name).append("[GAIN_TABLE_SIZE] = {");
        for (int i = 0; i < p.size(); i++) {
            if (i % 8 == 0) sb.append("\n    ");
            double v = f.applyAsDouble(p.get(i));
            if (!Double.isFinite(v)) v = 0;
            sb.append(String.format(Locale.ROOT, fmt, v)).append('f');
            if (i < p.size() - 1) sb.append(", ");
        }
        sb.append("\n};\n");
    }

    /** Export JSON complet (gains + modèle linéarisé + marges). */
    public static String toJson(GainSchedule s, Vehicle v) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("generator", "RocketSim 6-DOF");
        root.put("date", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        root.put("rocket", v.getRocket().getName());
        root.put("motor", v.getMotor().getDisplayName());
        root.put("mode", v.getMode().name());
        root.put("index", s.getIndex().name());
        root.put("controlLaw", "delta = Kp*e + Ki*int(e) - Kd*gyro ; roll: delta_r = -(KpRoll*phi + KdRoll*p)");
        Map<String, Object> act = new LinkedHashMap<>();
        act.put("tvcMaxDeflectionDeg", v.getTvc().maxDeflectionDeg);
        act.put("tvcSlewRateDegS", v.getTvc().slewRateDegS);
        act.put("tvcLatencyS", v.getTvc().latencyS);
        act.put("finMaxDeflectionDeg", v.getFins().maxDeflectionDeg);
        root.put("actuators", act);
        List<Object> pts = new ArrayList<>();
        for (GainPoint g : s.getPoints()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("t", g.t());
            m.put("velocity", g.velocity());
            m.put("altitude", g.altitude());
            m.put("mach", g.mach());
            m.put("q", g.dynPressure());
            m.put("thrust", g.thrust());
            m.put("mass", g.mass());
            m.put("Iyy", g.iyy());
            m.put("Ixx", g.ixx());
            m.put("cg", g.cgX());
            m.put("cp", g.cpX());
            m.put("staticMarginCal", g.staticMarginCal());
            m.put("a", g.a());
            m.put("c", g.c());
            m.put("b", g.b());
            m.put("kp", g.kp());
            m.put("ki", g.ki());
            m.put("kd", g.kd());
            m.put("kpRoll", g.kpRoll());
            m.put("kdRoll", g.kdRoll());
            m.put("phaseMarginDeg", g.phaseMarginDeg());
            m.put("gainMarginDb", g.gainMarginDb());
            m.put("delayMarginMs", g.delayMarginMs());
            m.put("controllable", g.controllable());
            m.put("stable", g.closedLoopStable());
            m.put("note", g.note());
            pts.add(m);
        }
        root.put("points", pts);
        return MiniJson.writePretty(root);
    }

    /** Télémétrie complète au format CSV (séparateur ';', décimale '.'). */
    public static String telemetryCsv(SimulationResult r) {
        StringBuilder sb = new StringBuilder();
        sb.append("t;x;y;z;vx;vy;vz;speed;mach;q;alpha_deg;pitch_deg;yaw_deg;roll_deg;tilt_deg;" +
                "wx;wy;wz;thrust;mass;cg;cp;static_margin_cal;tvc_cmd_p;tvc_cmd_y;tvc_p;tvc_y;tvc_sat;" +
                "fin1;fin2;fin3;fin4;kp;ki;kd;phase\n");
        for (TelemetryFrame f : r.frames) {
            sb.append(String.format(Locale.ROOT,
                    "%.4f;%.3f;%.3f;%.3f;%.3f;%.3f;%.3f;%.3f;%.4f;%.1f;%.3f;%.3f;%.3f;%.3f;%.3f;" +
                            "%.4f;%.4f;%.4f;%.3f;%.5f;%.4f;%.4f;%.3f;%.3f;%.3f;%.3f;%.3f;%d;%.2f;%.2f;%.2f;%.2f;%.5f;%.5f;%.5f;%s%n",
                    f.t(), f.position().x, f.position().y, f.position().z, f.velocity().x, f.velocity().y,
                    f.velocity().z, f.airspeed(), f.mach(), f.dynamicPressure(), f.alphaDeg(), f.pitchDeg(), f.yawDeg(),
                    f.rollDeg(), f.tiltDeg(), f.angularRate().x, f.angularRate().y, f.angularRate().z, f.thrust(),
                    f.mass(), f.cgX(), f.cpX(), f.staticMarginCal(), f.tvcCmdPitchDeg(), f.tvcCmdYawDeg(),
                    f.tvcPitchDeg(), f.tvcYawDeg(), f.tvcSaturated() ? 1 : 0, f.finDeflectionDeg()[0],
                    f.finDeflectionDeg()[1], f.finDeflectionDeg()[2], f.finDeflectionDeg()[3], f.kp(), f.ki(), f.kd(),
                    f.phase()));
        }
        return sb.toString();
    }
}
