package fr.rocketsim.desktop.view;

import fr.rocketsim.core.sim.FlightEvent;
import fr.rocketsim.core.sim.SimulationResult;
import fr.rocketsim.core.sim.TelemetryFrame;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Line;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Tableau de bord de télémétrie : graphiques synchronisés (même axe temporel,
 * curseur commun piloté par la tête de lecture).
 */
public final class TelemetryDashboard extends GridPane {
    private final List<ChartBox> charts = new ArrayList<>();
    private final ChartBox altitude, speed, mach, angles, roll, tvc, margin, alpha;
    private double tMax = 10;

    public TelemetryDashboard() {
        altitude = new ChartBox("Altitude z(t)", "m");
        speed = new ChartBox("Vitesse verticale v_z(t)", "m/s");
        mach = new ChartBox("Mach et pression dynamique (kPa)", "");
        angles = new ChartBox("Tangage / lacet vs consigne (0°)", "°");
        roll = new ChartBox("Roulis : angle (±180°) et vitesse", "° | °/s");
        tvc = new ChartBox("Commande actionneurs δ_tvc(t) / gouvernes", "°");
        margin = new ChartBox("Marge statique dynamique", "calibres");
        alpha = new ChartBox("Incidence α et inclinaison", "°");
        charts.addAll(List.of(altitude, speed, mach, angles, roll, tvc, margin, alpha));
        for (int i = 0; i < charts.size(); i++) {
            add(charts.get(i), i % 2, i / 2);
            GridPane.setHgrow(charts.get(i), Priority.ALWAYS);
            GridPane.setVgrow(charts.get(i), Priority.ALWAYS);
        }
        setHgap(4);
        setVgap(4);
    }

    public void setData(List<TelemetryFrame> frames, SimulationResult res, double tvcMax) {
        for (ChartBox c : charts) c.chart.getData().clear();
        if (frames == null || frames.isEmpty()) return;
        tMax = frames.get(frames.size() - 1).t();
        int step = Math.max(1, frames.size() / 900);
        altitude.add("z", frames, step, TelemetryFrame::altitude);
        speed.add("v_z", frames, step, TelemetryFrame::verticalSpeed);
        speed.add("|V| air", frames, step, TelemetryFrame::airspeed);
        mach.add("Mach", frames, step, TelemetryFrame::mach);
        mach.add("q (kPa)", frames, step, f -> f.dynamicPressure() / 1000);
        angles.add("Tangage (E)", frames, step, TelemetryFrame::pitchDeg);
        angles.add("Lacet (N)", frames, step, TelemetryFrame::yawDeg);
        angles.add("Consigne", frames, step, f -> 0);
        roll.add("Roulis φ", frames, step, f -> wrap(f.rollDeg()));
        roll.add("p (°/s)", frames, step, f -> Math.toDegrees(f.angularRate().x));
        alpha.add("α", frames, step, TelemetryFrame::alphaDeg);
        alpha.add("Inclinaison", frames, step, TelemetryFrame::tiltDeg);
        tvc.add("δ tangage cmd", frames, step, TelemetryFrame::tvcCmdPitchDeg);
        tvc.add("δ tangage réel", frames, step, TelemetryFrame::tvcPitchDeg);
        tvc.add("δ lacet réel", frames, step, TelemetryFrame::tvcYawDeg);
        tvc.add("Gouverne 1", frames, step, f -> f.finDeflectionDeg()[0]);
        tvc.add("+δmax", frames, step, f -> tvcMax);
        tvc.add("−δmax", frames, step, f -> -tvcMax);
        margin.add("Marge statique", frames, step, f -> Math.max(-10, Math.min(10, f.staticMarginCal())));
        for (ChartBox c : charts) {
            NumberAxis x = (NumberAxis) c.chart.getXAxis();
            x.setAutoRanging(false);
            x.setLowerBound(0);
            x.setUpperBound(Math.ceil(tMax));
            x.setTickUnit(Math.max(1, Math.ceil(tMax / 10)));
        }
        // Marqueurs d'événements (burnout, instabilité, apogée)
        for (ChartBox c : charts) c.clearMarkers();
        if (res != null) {
            for (FlightEvent e : res.events) {
                if (e.type() == FlightEvent.Type.BURNOUT || e.type() == FlightEvent.Type.INSTABILITY
                        || e.type() == FlightEvent.Type.APOGEE) {
                    String cls = e.type() == FlightEvent.Type.INSTABILITY ? "marker-instab" : "marker-event";
                    for (ChartBox c : charts) c.addMarker(e.t(), cls);
                }
            }
        }
    }

    private static double wrap(double deg) {
        double d = ((deg + 180) % 360 + 360) % 360 - 180;
        return d;
    }

    public void setCursor(double t) {
        for (ChartBox c : charts) c.setCursor(t);
    }

    /** Graphique + calque de curseur / marqueurs. */
    private static final class ChartBox extends StackPane {
        final LineChart<Number, Number> chart;
        final Pane overlay = new Pane();
        final Line cursor = new Line();
        final List<double[]> markerTimes = new ArrayList<>();
        final List<Line> markers = new ArrayList<>();
        double cursorT = 0;

        ChartBox(String title, String unit) {
            NumberAxis x = new NumberAxis();
            x.setLabel("t (s)");
            NumberAxis y = new NumberAxis();
            y.setLabel(unit);
            y.setForceZeroInRange(false);
            chart = new LineChart<>(x, y);
            chart.setTitle(title);
            chart.setCreateSymbols(false);
            chart.setAnimated(false);
            chart.setLegendVisible(true);
            chart.getStyleClass().add("telemetry-chart");
            overlay.setMouseTransparent(true);
            cursor.getStyleClass().add("chart-cursor");
            overlay.getChildren().add(cursor);
            getChildren().addAll(chart, overlay);
            chart.needsLayoutProperty().addListener((o, a, b) -> relayoutOverlay());
            widthProperty().addListener((o, a, b) -> relayoutOverlay());
            heightProperty().addListener((o, a, b) -> relayoutOverlay());
        }

        void add(String name, List<TelemetryFrame> frames, int step, ToDoubleFunction<TelemetryFrame> f) {
            XYChart.Series<Number, Number> s = new XYChart.Series<>();
            s.setName(name);
            List<XYChart.Data<Number, Number>> pts = new ArrayList<>();
            for (int i = 0; i < frames.size(); i += step) {
                double v = f.applyAsDouble(frames.get(i));
                if (Double.isFinite(v)) pts.add(new XYChart.Data<>(frames.get(i).t(), v));
            }
            s.getData().setAll(pts);
            chart.getData().add(s);
        }

        void clearMarkers() {
            overlay.getChildren().removeAll(markers);
            markers.clear();
            markerTimes.clear();
        }

        void addMarker(double t, String cls) {
            Line l = new Line();
            l.getStyleClass().add(cls);
            markers.add(l);
            markerTimes.add(new double[]{t});
            overlay.getChildren().add(0, l);
            relayoutOverlay();
        }

        void setCursor(double t) {
            cursorT = t;
            relayoutOverlay();
        }

        private void relayoutOverlay() {
            Node plot = chart.lookup(".chart-plot-background");
            if (plot == null) return;
            NumberAxis x = (NumberAxis) chart.getXAxis();
            Bounds pb = plot.localToScene(plot.getBoundsInLocal());
            Point2D topLeft = overlay.sceneToLocal(pb.getMinX(), pb.getMinY());
            Point2D bottom = overlay.sceneToLocal(pb.getMinX(), pb.getMaxY());
            if (topLeft == null || bottom == null) return;
            double xAxisOffset = overlay.sceneToLocal(x.localToScene(0, 0)).getX();
            position(cursor, xAxisOffset + x.getDisplayPosition(cursorT), topLeft.getY(), bottom.getY());
            for (int i = 0; i < markers.size(); i++)
                position(markers.get(i), xAxisOffset + x.getDisplayPosition(markerTimes.get(i)[0]), topLeft.getY(), bottom.getY());
        }

        private static void position(Line l, double px, double y0, double y1) {
            l.setStartX(px);
            l.setEndX(px);
            l.setStartY(y0);
            l.setEndY(y1);
        }
    }
}
