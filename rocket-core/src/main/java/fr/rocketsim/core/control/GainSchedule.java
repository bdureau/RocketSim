package fr.rocketsim.core.control;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Table de gains évolutifs (gain scheduling) indexée par le temps depuis
 * l'allumage ou par la vitesse air.
 */
public final class GainSchedule {
    public enum Index { TIME, VELOCITY }

    private final List<GainPoint> points;
    private Index index = Index.TIME;

    public GainSchedule(List<GainPoint> points) {
        this.points = new ArrayList<>(points);
    }

    public List<GainPoint> getPoints() { return Collections.unmodifiableList(points); }
    public Index getIndex() { return index; }
    public void setIndex(Index i) { this.index = i; }
    public boolean isEmpty() { return points.isEmpty(); }

    /** Gains interpolés à l'instant {@code t} (ou à la vitesse {@code v} selon l'index). */
    public GainPoint lookup(double t, double v) {
        if (points.isEmpty()) return null;
        if (index == Index.VELOCITY) return lookupVelocity(v, t);
        if (t <= points.get(0).t()) return points.get(0);
        GainPoint last = points.get(points.size() - 1);
        if (t >= last.t()) return last;
        int lo = 0, hi = points.size() - 1;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (points.get(mid).t() <= t) lo = mid; else hi = mid;
        }
        GainPoint p = points.get(lo), q = points.get(hi);
        return GainPoint.lerp(p, q, (t - p.t()) / (q.t() - p.t()));
    }

    /**
     * Indexation par la vitesse : on distingue la phase propulsée (vitesse croissante)
     * de la phase balistique (vitesse décroissante) en utilisant le temps pour choisir
     * le segment, puis la vitesse pour interpoler dans ce segment.
     */
    private GainPoint lookupVelocity(double v, double t) {
        GainPoint best = null;
        double bestDt = Double.MAX_VALUE;
        for (int i = 0; i + 1 < points.size(); i++) {
            GainPoint p = points.get(i), q = points.get(i + 1);
            double vmin = Math.min(p.velocity(), q.velocity()), vmax = Math.max(p.velocity(), q.velocity());
            if (v < vmin || v > vmax || vmax - vmin < 1e-9) continue;
            double u = (v - p.velocity()) / (q.velocity() - p.velocity());
            GainPoint g = GainPoint.lerp(p, q, u);
            double dt = Math.abs(g.t() - t);
            if (dt < bestDt) { bestDt = dt; best = g; }
        }
        return best != null ? best : lookupTimeFallback(t);
    }

    private GainPoint lookupTimeFallback(double t) {
        Index save = index;
        index = Index.TIME;
        GainPoint g = lookup(t, 0);
        index = save;
        return g;
    }

    /**
     * Dernier instant où le contrôle de tangage est garanti (autorité suffisante pour
     * compenser l'incidence de référence) : fenêtre de stabilité contrôlée.
     */
    public double firstControllableTime() {
        for (GainPoint p : points) if (p.controllable()) return p.t();
        return Double.NaN;
    }

    public double lastControllableTime() {
        double tEnd = Double.NaN;
        boolean started = false;
        for (GainPoint p : points) {
            if (p.controllable()) { started = true; tEnd = p.t(); }
            else if (started) break;
        }
        return tEnd;
    }
}
