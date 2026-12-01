package fr.rocketsim.desktop.view;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.control.AutoTuner;
import fr.rocketsim.core.control.GainPoint;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.geometry.Orientation;

import java.util.Locale;
import java.util.function.Function;

/** Table de séquencement des gains + courbes Kp/Ki/Kd et a/b. */
public final class GainsView extends SplitPane {
    private final TableView<GainPoint> table = new TableView<>();
    private final LineChart<Number, Number> gainChart, plantChart;

    public GainsView() {
        setOrientation(Orientation.VERTICAL);
        col("t (s)", g -> f(g.t(), 2));
        col("V (m/s)", g -> f(g.velocity(), 1));
        col("Mach", g -> f(g.mach(), 3));
        col("q (Pa)", g -> f(g.dynPressure(), 0));
        col("F (N)", g -> f(g.thrust(), 2));
        col("Iyy (kg·m²)", g -> String.format(Locale.ROOT, "%.3e", g.iyy()));
        col(tr("ui.gains.col.margin"), g -> f(g.staticMarginCal(), 2));
        col("a (1/s²)", g -> f(g.a(), 2));
        col("b (1/s²)", g -> f(g.b(), 2));
        col("Kp", g -> f(g.kp(), 4));
        col("Ki", g -> f(g.ki(), 4));
        col("Kd", g -> f(g.kd(), 4));
        col(tr("ui.gains.col.kpRoll"), g -> f(g.kpRoll(), 4));
        col(tr("ui.gains.col.kdRoll"), g -> f(g.kdRoll(), 4));
        col("ωn (rad/s)", g -> f(g.naturalFreq(), 1));
        col(tr("ui.gains.col.pm"), g -> f(g.phaseMarginDeg(), 1));
        col(tr("ui.gains.col.gm"), g -> f(g.gainMarginDb(), 1));
        col(tr("ui.gains.col.delay"), g -> f(g.delayMarginMs(), 1));
        col(tr("ui.gains.col.note"), GainPoint::note);
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(GainPoint item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("row-bad", "row-warn");
                if (item == null || empty) return;
                if (!item.controllable()) getStyleClass().add("row-bad");
                else if (!item.closedLoopStable() || item.phaseMarginDeg() < 30) getStyleClass().add("row-warn");
            }
        });
        gainChart = chart(tr("ui.gains.chart.gains"));
        plantChart = chart(tr("ui.gains.chart.plant"));
        SplitPane charts = new SplitPane(gainChart, plantChart);
        getItems().addAll(table, charts);
        setDividerPositions(0.55);
    }

    private static String f(double v, int d) {
        return Double.isFinite(v) ? String.format(Locale.ROOT, "%." + d + "f", v) : "—";
    }

    private void col(String name, Function<GainPoint, String> fn) {
        TableColumn<GainPoint, String> c = new TableColumn<>(name);
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(fn.apply(cd.getValue())));
        c.setSortable(false);
        table.getColumns().add(c);
    }

    private static LineChart<Number, Number> chart(String title) {
        NumberAxis x = new NumberAxis();
        x.setLabel("t (s)");
        NumberAxis y = new NumberAxis();
        LineChart<Number, Number> c = new LineChart<>(x, y);
        c.setTitle(title);
        c.setCreateSymbols(false);
        c.setAnimated(false);
        return c;
    }

    public void setResult(AutoTuner.Result r) {
        table.getItems().clear();
        gainChart.getData().clear();
        plantChart.getData().clear();
        if (r == null) return;
        table.getItems().setAll(r.schedule().getPoints());
        gainChart.getData().add(series("Kp", r, GainPoint::kp));
        gainChart.getData().add(series("Ki", r, GainPoint::ki));
        gainChart.getData().add(series("Kd", r, GainPoint::kd));
        plantChart.getData().add(series(tr("ui.gains.series.a"), r, GainPoint::a));
        plantChart.getData().add(series(tr("ui.gains.series.b"), r, GainPoint::b));
        plantChart.getData().add(series(tr("ui.gains.series.c"), r, GainPoint::c));
    }

    private static XYChart.Series<Number, Number> series(String name, AutoTuner.Result r, Function<GainPoint, Double> f) {
        XYChart.Series<Number, Number> s = new XYChart.Series<>();
        s.setName(name);
        for (GainPoint g : r.schedule().getPoints()) {
            double v = f.apply(g);
            if (Double.isFinite(v)) s.getData().add(new XYChart.Data<>(g.t(), v));
        }
        return s;
    }
}
