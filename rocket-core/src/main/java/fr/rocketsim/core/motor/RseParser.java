package fr.rocketsim.core.motor;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.io.XmlUtil;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser for the RockSim Engine format (.rse, XML).
 * <pre>
 * &lt;engine-database&gt;&lt;engine-list&gt;
 *   &lt;engine mfg="AeroTech" code="F10" dia="29." len="93." initWt="82.9" propWt="40.7" delays="4,6,8" ...&gt;
 *     &lt;data&gt;&lt;eng-data t="0.0" f="0.0" m="40.7"/&gt; ...&lt;/data&gt;
 *   &lt;/engine&gt;
 * &lt;/engine-list&gt;&lt;/engine-database&gt;
 * </pre>
 * Dimensions in mm, masses in g.
 */
public final class RseParser {

    private RseParser() { }

    public static List<Motor> parse(InputStream in, String sourceName) throws IOException {
        Document doc = XmlUtil.parse(in);
        NodeList engines = doc.getElementsByTagName("engine");
        List<Motor> out = new ArrayList<>();
        for (int i = 0; i < engines.getLength(); i++) {
            Element e = (Element) engines.item(i);
            String mfg = e.getAttribute("mfg");
            String code = e.getAttribute("code");
            double dia = XmlUtil.attrDouble(e, "dia", 0) / 1000.0;
            double len = XmlUtil.attrDouble(e, "len", 0) / 1000.0;
            double initWt = XmlUtil.attrDouble(e, "initWt", 0) / 1000.0;
            double propWt = XmlUtil.attrDouble(e, "propWt", 0) / 1000.0;
            String delays = e.getAttribute("delays");
            NodeList data = e.getElementsByTagName("eng-data");
            List<double[]> pts = new ArrayList<>();
            boolean hasMass = true;
            for (int j = 0; j < data.getLength(); j++) {
                Element d = (Element) data.item(j);
                double t = XmlUtil.attrDouble(d, "t", Double.NaN);
                double f = XmlUtil.attrDouble(d, "f", Double.NaN);
                double m = XmlUtil.attrDouble(d, "m", Double.NaN);
                if (Double.isNaN(t) || Double.isNaN(f)) continue;
                if (Double.isNaN(m)) hasMass = false;
                if (!pts.isEmpty() && t <= pts.get(pts.size() - 1)[0]) continue;
                pts.add(new double[]{t, f, m});
            }
            if (pts.size() < 2) continue;
            double[] ta = new double[pts.size()], fa = new double[pts.size()], ma = new double[pts.size()];
            for (int j = 0; j < pts.size(); j++) {
                ta[j] = pts.get(j)[0];
                fa[j] = pts.get(j)[1];
                // In .rse files, "m" is the remaining propellant mass in grams
                ma[j] = pts.get(j)[2] / 1000.0;
            }
            if (hasMass && propWt <= 0) propWt = ma[0];
            out.add(new Motor(mfg, code, dia, len, propWt, initWt, delays, ta, fa,
                    hasMass && ma[0] > 0 ? ma : null, false, sourceName));
        }
        if (out.isEmpty()) throw new IOException(tr("err.noMotorIn", sourceName));
        return out;
    }
}
