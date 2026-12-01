package fr.rocketsim.core.aero;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.actuator.ActiveFinConfig;
import fr.rocketsim.core.rocket.AxisymmetricComponent;
import fr.rocketsim.core.rocket.FinSet;
import fr.rocketsim.core.rocket.NoseCone;
import fr.rocketsim.core.rocket.RingComponent;
import fr.rocketsim.core.rocket.Rocket;
import fr.rocketsim.core.rocket.RocketComponent;
import fr.rocketsim.core.rocket.Shape;

import java.util.ArrayList;
import java.util.List;

/**
 * Modèle aérodynamique "Barrowman étendu" :
 * <ul>
 *   <li>Ogive / transitions : théorie des corps élancés, CNα = 2(A_ar - A_av)/A_ref,
 *       CP = (x_ar·A_ar - x_av·A_av - V) / (A_ar - A_av).</li>
 *   <li>Ailerons : pente de portance de Diederich (inclut la compressibilité de
 *       Prandtl-Glauert), facteur d'interférence corps-ailerons 1 + r/(s+r),
 *       CP de Barrowman ; régime supersonique d'Ackeret (4/β).</li>
 *   <li>Portance du corps à forte incidence (Galejs) : CN = K·(A_plan/A_ref)·sin²α, K = 1,1.</li>
 *   <li>Traînée axiale : frottement (Schlichting turbulent + rugosité), pression
 *       d'ogive et de bord d'attaque, culot (réduit pendant la propulsion), onde transsonique.</li>
 *   <li>Amortissements : tangage (Σ CNα·(x-x_CG)²), écoulement transverse du corps, roulis.</li>
 * </ul>
 */
public final class AeroModel {
    private static final double BODY_LIFT_K = 1.1;
    private static final double ROUGHNESS = 20e-6;   // m (peinture standard)

    private final double refRadius, refArea, length;
    private final List<LiftPart> parts = new ArrayList<>();
    private final List<FinPart> fins = new ArrayList<>();
    private FinPart activeFins;
    private final double activeFinProfileDrag, activeFinArea;
    private final double bodyPlanArea, bodyPlanX;
    private final double bodyWetted, finWetted, finThicknessRatio;
    private final double noseConePressureCd;
    private final double aftRadius, finLeadingEdgeArea, finBaseArea;
    private final boolean roundedFins;
    private final double launchLugFrontal;
    private final double[][] bodySlices; // {x, r, dx}
    private double cdMultiplier = 1.0;

    /** Contributeur linéaire à la portance (ogive, transition). */
    private record LiftPart(String name, double cnAlpha, double xcp) { }

    /** Aileron (fixe ou actif) : la pente dépend du Mach. */
    private static final class FinPart {
        String name;
        int count;
        double area, span, aspectRatio, midSweep, xcp, interference, rollArm, cantRad, efficiency = 1;
    }

    public AeroModel(Rocket rocket, ActiveFinConfig active) {
        this.refRadius = rocket.getReferenceRadius();
        this.refArea = Math.PI * refRadius * refRadius;
        this.length = rocket.getLength();

        double planA = 0, planAx = 0, wet = 0;
        double noseCd = 0;
        double lastAft = 0;
        List<double[]> slices = new ArrayList<>();
        for (RocketComponent c : rocket.getSections()) {
            if (!(c instanceof AxisymmetricComponent a)) continue;
            double r1 = a.radiusAt(0), r2 = a.radiusAt(a.getLength());
            double A1 = Math.PI * r1 * r1, A2 = Math.PI * r2 * r2;
            if (Math.abs(A2 - A1) > 1e-10) {
                double xcp = c.getXTop() + (a.getLength() * A2 - a.getVolume()) / (A2 - A1);
                parts.add(new LiftPart(c.getName(), 2 * (A2 - A1) / refArea, xcp));
            }
            double[] pf = a.getPlanform();
            planA += pf[0];
            planAx += pf[0] * (c.getXTop() + pf[1]);
            wet += a.getWettedArea();
            if (c instanceof NoseCone n && n.getShape() == Shape.CONICAL) {
                double half = Math.atan2(n.getAftRadius(), n.getLength());
                noseCd = 0.8 * Math.pow(Math.sin(half), 2);
            }
            int ns = 20;
            for (int i = 0; i < ns; i++) {
                double dx = a.getLength() / ns;
                double xl = (i + 0.5) * dx;
                slices.add(new double[]{c.getXTop() + xl, a.radiusAt(xl), dx});
            }
            lastAft = r2;
        }
        this.bodyPlanArea = planA;
        this.bodyPlanX = planA > 0 ? planAx / planA : length / 2;
        this.bodyWetted = wet;
        this.noseConePressureCd = noseCd;
        this.aftRadius = lastAft;
        this.bodySlices = slices.toArray(new double[0][]);

        double finWet = 0, tc = 0, leArea = 0, baseArea = 0, lug = 0;
        boolean rounded = true;
        for (RocketComponent c : rocket.getAllComponents()) {
            if (c instanceof FinSet f && f.getSpan() > 0) {
                FinPart p = new FinPart();
                p.name = f.getName();
                p.count = f.getCount();
                p.area = f.getFinArea();
                p.span = f.getSpan();
                p.aspectRatio = 2 * f.getSpan() * f.getSpan() / Math.max(p.area, 1e-9);
                p.midSweep = f.getMidChordSweep();
                double cr = f.getRootChord(), ct = f.getTipChord(), xs = f.getSweep();
                double sum = cr + ct;
                p.xcp = f.getXTop() + xs * (cr + 2 * ct) / (3 * sum) + (sum - cr * ct / sum) / 6.0;
                double rt = f.getBodyRadius();
                p.interference = 1 + rt / (f.getSpan() + rt);
                p.rollArm = rt + f.getCentroid()[1];
                p.cantRad = Math.toRadians(f.getCantDeg());
                fins.add(p);
                finWet += 2 * p.count * p.area;
                tc = Math.max(tc, f.getThickness() / Math.max(f.getMeanChord(), 1e-6));
                leArea += p.count * f.getThickness() * f.getSpan();
                if (f.getCrossSection() == FinSet.CrossSection.SQUARE) {
                    rounded = false;
                    baseArea += p.count * f.getThickness() * f.getSpan();
                }
            }
            if (c instanceof RingComponent r && r.getKind() == RingComponent.Kind.LAUNCH_LUG) {
                lug += Math.PI * (r.getOuterRadius() * r.getOuterRadius() - r.getInnerRadius() * r.getInnerRadius());
            }
        }
        if (active != null) {
            FinPart p = new FinPart();
            p.name = tr("aero.activeFins");
            p.count = 4;
            p.area = active.area();
            p.span = active.span;
            p.aspectRatio = active.aspectRatio();
            p.midSweep = Math.atan2(active.sweep + active.tipChord / 2 - active.rootChord / 2, active.span);
            p.xcp = active.centerOfPressureX();
            double rt = Math.max(rocket.bodyRadiusAt(active.leadingEdgeX + 1e-6), 0.5 * refRadius);
            p.interference = 1 + rt / (active.span + rt);
            p.rollArm = active.rollArm(rt);
            p.efficiency = active.profile.liftEfficiency;
            activeFins = p;
            finWet += 2 * 4 * p.area;
            this.activeFinProfileDrag = active.profile.profileDrag;
            this.activeFinArea = 4 * p.area;
            if (!active.includePassiveLift) p.efficiency = -p.efficiency; // marqueur : exclu de la portance passive
        } else {
            this.activeFinProfileDrag = 0;
            this.activeFinArea = 0;
        }
        this.finWetted = finWet;
        this.finThicknessRatio = tc;
        this.finLeadingEdgeArea = leArea;
        this.finBaseArea = baseArea;
        this.roundedFins = rounded;
        this.launchLugFrontal = lug;
    }

    // ---------------------------------------------------------------- portance

    private static double beta(double mach) {
        return Math.sqrt(Math.max(Math.abs(1 - mach * mach), 0.09));
    }

    /** Pente de portance d'UN aileron rapportée à A_ref (par radian), hors interférence. */
    private double finCnAlphaSingle(FinPart p, double mach) {
        double sub = 2 * Math.PI * p.aspectRatio * (p.area / refArea)
                / (2 + Math.sqrt(4 + Math.pow(beta(Math.min(mach, 0.9)) * p.aspectRatio / Math.cos(p.midSweep), 2)));
        if (mach <= 0.9) return sub;
        double sup = 4.0 / beta(Math.max(mach, 1.2)) * (p.area / refArea);
        if (mach >= 1.2) return sup;
        double u = (mach - 0.9) / 0.3;
        return sub * (1 - u) + sup * u;
    }

    /** Pente pour un jeu de N ailerons (plan de tangage), interférence incluse. */
    private double finSetCnAlpha(FinPart p, double mach) {
        double single = finCnAlphaSingle(p, mach);
        double nFactor;
        switch (p.count) {
            case 1: nFactor = 0.5; break;
            case 2: nFactor = 1.0; break;
            case 3: nFactor = 1.5; break;
            case 4: nFactor = 2.0; break;
            case 5: nFactor = 2.5 * 0.948; break;
            case 6: nFactor = 3.0 * 0.913; break;
            case 7: nFactor = 3.5 * 0.854; break;
            default: nFactor = p.count / 2.0 * 0.81;
        }
        return single * nFactor * p.interference * Math.abs(p.efficiency);
    }

    /**
     * Coefficients aérodynamiques à l'incidence {@code alpha} (rad, ≥ 0) et au Mach donné.
     */
    public Coefficients coefficients(double alpha, double mach) {
        double sa = Math.sin(alpha);
        double cnaSum = 0, momentSum = 0;
        for (LiftPart p : parts) {
            cnaSum += p.cnAlpha;
            momentSum += p.cnAlpha * p.xcp;
        }
        for (FinPart f : fins) {
            double c = finSetCnAlpha(f, mach);
            cnaSum += c;
            momentSum += c * f.xcp;
        }
        if (activeFins != null && activeFins.efficiency > 0) {
            double c = finSetCnAlpha(activeFins, mach);
            cnaSum += c;
            momentSum += c * activeFins.xcp;
        }
        double xcpLinear = cnaSum != 0 ? momentSum / cnaSum : length / 2;
        double cnLin = cnaSum * sa;
        double cnBody = BODY_LIFT_K * bodyPlanArea / refArea * sa * sa;
        double cn = cnLin + cnBody;
        double xcp = Math.abs(cn) > 1e-9 ? (cnLin * xcpLinear + cnBody * bodyPlanX) / cn : xcpLinear;
        return new Coefficients(cn, cnaSum, xcp, xcpLinear);
    }

    /** Résultat du calcul de portance. */
    public record Coefficients(double cn, double cnAlpha, double xcp, double xcpAlpha0) { }

    // ---------------------------------------------------------------- traînée

    /**
     * Coefficient de traînée axiale (rapporté à A_ref).
     *
     * @param mach             nombre de Mach
     * @param speed            vitesse air (m/s)
     * @param kinVisc          viscosité cinématique (m²/s)
     * @param thrusting        moteur en fonctionnement (réduction de la traînée de culot)
     * @param nozzleRadius     rayon de la tuyère / du moteur (m)
     */
    public double dragCoefficient(double mach, double speed, double kinVisc, boolean thrusting, double nozzleRadius) {
        double re = Math.max(speed, 0.1) * length / kinVisc;
        double cf;
        if (re < 1e4) cf = 1.48e-2;
        else cf = 1.0 / Math.pow(1.50 * Math.log(re) - 5.6, 2);
        double cfRough = 0.032 * Math.pow(ROUGHNESS / Math.max(length, 0.01), 0.2);
        cf = Math.max(cf, cfRough);
        // Correction de compressibilité
        if (mach < 1) cf *= 1 - 0.1 * mach * mach;
        else cf /= Math.pow(1 + 0.15 * mach * mach, 0.58);

        double fineness = length / (2 * refRadius);
        double cdFriction = cf * ((1 + 1 / (2 * fineness)) * bodyWetted + (1 + 2 * finThicknessRatio) * finWetted) / refArea;

        // Pression d'ogive
        double cdNose = noseConePressureCd;
        if (mach > 0.8) cdNose += 0.15 * Math.min(1, (mach - 0.8) / 0.4) * (noseConePressureCd > 0 ? 1 : 0.5);

        // Bords d'attaque des ailerons
        double qStag = mach < 0.9 ? Math.pow(1 - mach * mach, -0.417) - 1 : 1 - 1.785 * (mach - 0.9);
        double cdLE = (roundedFins ? 0.8 * 0.5 : 0.85) * Math.max(0.1, 0.1 + qStag) * finLeadingEdgeArea / refArea;

        // Culot (corps + bords de fuite carrés des ailerons)
        double cdBaseCoef = mach < 1 ? 0.12 + 0.13 * mach * mach : 0.25 / mach;
        double baseArea = Math.PI * aftRadius * aftRadius;
        if (thrusting) baseArea = Math.max(0, baseArea - Math.PI * nozzleRadius * nozzleRadius);
        double cdBase = cdBaseCoef * (baseArea + finBaseArea) / refArea;

        // Tube de guidage, gouvernes actives (traînée de profil)
        double cdLug = 1.2 * launchLugFrontal / refArea;
        double cdActive = activeFinProfileDrag * activeFinArea / refArea;

        // Onde transsonique (approximation)
        double cdWave = 0;
        if (mach > 0.85) {
            double peak = 0.35 / Math.max(fineness / 8, 0.5);
            cdWave = mach < 1.1 ? peak * (mach - 0.85) / 0.25 : peak * Math.max(0.4, 1 - 0.5 * (mach - 1.1));
        }
        return cdMultiplier * (cdFriction + cdNose + cdLE + cdBase + cdLug + cdActive + cdWave);
    }

    // ---------------------------------------------------------------- amortissements

    /** Σ CNα_i·(x_i - x_CG)² (m²) : amortissement aérodynamique linéaire de tangage. */
    public double pitchDampingSum(double xcg, double mach) {
        double s = 0;
        for (LiftPart p : parts) s += Math.abs(p.cnAlpha) * Math.pow(p.xcp - xcg, 2);
        for (FinPart f : fins) s += finSetCnAlpha(f, mach) * Math.pow(f.xcp - xcg, 2);
        if (activeFins != null && activeFins.efficiency > 0)
            s += finSetCnAlpha(activeFins, mach) * Math.pow(activeFins.xcp - xcg, 2);
        return s;
    }

    /**
     * Amortissement non linéaire par écoulement transverse du corps (Cd_c = 1,1) :
     * M = -½ρ·ω|ω|·Σ 2r·dx·Cd_c·|x - x_CG|³. Renvoie la somme (m⁵).
     */
    public double bodyCrossflowDamping(double xcg) {
        double s = 0;
        for (double[] sl : bodySlices) s += 2 * sl[1] * sl[2] * 1.1 * Math.pow(Math.abs(sl[0] - xcg), 3);
        return s;
    }

    /** Σ N·CNα1·r² (m²) : amortissement de roulis (M = -½ρV·A_ref·Σ·p). */
    public double rollDampingSum(double mach) {
        double s = 0;
        for (FinPart f : fins) s += f.count * finCnAlphaSingle(f, mach) * f.rollArm * f.rollArm;
        if (activeFins != null) s += 4 * finCnAlphaSingle(activeFins, mach) * activeFins.rollArm * activeFins.rollArm;
        return s;
    }

    /** Coefficient de couple de roulis dû au calage (cant) des ailerons fixes (m) : M = q·A_ref·valeur. */
    public double rollForcingFromCant(double mach) {
        double s = 0;
        for (FinPart f : fins) s += f.count * finCnAlphaSingle(f, mach) * f.cantRad * f.rollArm;
        return s;
    }

    // ---------------------------------------------------------------- gouvernes actives

    public boolean hasActiveFins() { return activeFins != null; }

    /** Force normale d'une gouverne par radian de braquage, rapportée à q·A_ref. */
    public double activeFinForcePerRad(double mach) {
        if (activeFins == null) return 0;
        return finCnAlphaSingle(activeFins, mach) * activeFins.interference * Math.abs(activeFins.efficiency);
    }

    public double activeFinCpX() { return activeFins == null ? 0 : activeFins.xcp; }
    public double activeFinRollArm() { return activeFins == null ? 0 : activeFins.rollArm; }

    // ---------------------------------------------------------------- accesseurs

    public double getRefArea() { return refArea; }
    public double getRefRadius() { return refRadius; }
    public double getRefDiameter() { return 2 * refRadius; }
    public double getLength() { return length; }
    public void setCdMultiplier(double k) { this.cdMultiplier = k; }
    public double getCdMultiplier() { return cdMultiplier; }

    /** Détail des contributions (pour l'affichage console / UI). */
    public String describe(double mach) {
        StringBuilder sb = new StringBuilder();
        for (LiftPart p : parts)
            sb.append(String.format("  %-22s CNα = %6.3f /rad   X_CP = %.4f m%n", p.name, p.cnAlpha, p.xcp));
        for (FinPart f : fins)
            sb.append(String.format("  %-22s CNα = %6.3f /rad   X_CP = %.4f m (N=%d, K=%.2f)%n", f.name,
                    finSetCnAlpha(f, mach), f.xcp, f.count, f.interference));
        if (activeFins != null)
            sb.append(String.format("  %-22s CNα = %6.3f /rad   X_CP = %.4f m%s%n", activeFins.name,
                    finSetCnAlpha(activeFins, mach), activeFins.xcp,
                    activeFins.efficiency > 0 ? "" : tr("aero.excluded")));
        return sb.toString();
    }
}
