package fr.rocketsim.core.io;

import fr.rocketsim.core.rocket.AxisymmetricComponent;
import fr.rocketsim.core.rocket.BodyTube;
import fr.rocketsim.core.rocket.FinSet;
import fr.rocketsim.core.rocket.MassObject;
import fr.rocketsim.core.rocket.MotorMountable;
import fr.rocketsim.core.rocket.NoseCone;
import fr.rocketsim.core.rocket.RingComponent;
import fr.rocketsim.core.rocket.Rocket;
import fr.rocketsim.core.rocket.RocketComponent;
import fr.rocketsim.core.rocket.Shape;
import fr.rocketsim.core.rocket.Transition;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Parseur OpenRocket (.ork). Le fichier est une archive ZIP contenant un XML
 * (rocket.ork) ; les très anciennes versions sont en XML brut ou gzip :
 * les trois cas sont détectés par les octets magiques.
 * <p>
 * Gère les deux conventions de positionnement : {@code <position type="...">}
 * (OpenRocket ≤ 15) et {@code <axialoffset method="...">} (OpenRocket ≥ 22),
 * les rayons "auto", les surcharges de masse / CG et les matériaux.
 */
public final class OrkParser {

    private Rocket rocket;

    public static Rocket parse(InputStream in, String sourceName) throws IOException {
        return new OrkParser().doParse(in.readAllBytes(), sourceName);
    }

    private Rocket doParse(byte[] raw, String src) throws IOException {
        byte[] xml = unwrap(raw);
        Document doc = XmlUtil.parse(new ByteArrayInputStream(xml));
        Element root = doc.getDocumentElement();
        if (!root.getTagName().equalsIgnoreCase("openrocket"))
            throw new IOException("Ce fichier n'est pas un document OpenRocket (racine <" + root.getTagName() + ">)");
        Element r = XmlUtil.child(root, "rocket");
        if (r == null) throw new IOException("Élément <rocket> introuvable");
        rocket = new Rocket();
        rocket.setSourceFile(src);
        rocket.setName(XmlUtil.text(r, "name", "Fusée OpenRocket"));
        Element subs = XmlUtil.child(r, "subcomponents");
        double cursor = 0;
        int stages = 0;
        for (Element stage : XmlUtil.children(subs)) {
            if (!stage.getTagName().equalsIgnoreCase("stage")) continue;
            stages++;
            for (Element e : XmlUtil.children(XmlUtil.child(stage, "subcomponents"))) {
                RocketComponent c = createExternal(e);
                if (c == null) {
                    String tag = e.getTagName().toLowerCase(Locale.ROOT);
                    if (tag.contains("pod") || tag.contains("parallel"))
                        rocket.warn("Booster / pod '" + XmlUtil.text(e, "name", tag) + "' ignoré (non supporté)");
                    continue;
                }
                c.setXTop(cursor);
                cursor += c.getLength();
                rocket.addSection(c);
                parseChildren(e, c);
            }
        }
        if (stages > 1) rocket.warn(stages + " étages détectés : simulés comme un seul corps (pas de séparation).");
        if (rocket.getSections().isEmpty()) throw new IOException("Aucun composant de structure trouvé");
        resolveAutoRadii();
        return rocket;
    }

    /** Détection ZIP / GZIP / XML brut. */
    static byte[] unwrap(byte[] raw) throws IOException {
        if (raw.length > 2 && raw[0] == 'P' && raw[1] == 'K') {
            try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(raw))) {
                ZipEntry ze;
                byte[] fallback = null;
                while ((ze = zis.getNextEntry()) != null) {
                    String n = ze.getName().toLowerCase(Locale.ROOT);
                    if (ze.isDirectory()) continue;
                    byte[] data = zis.readAllBytes();
                    if (n.endsWith(".ork") || n.endsWith("rocket.ork")) return data;
                    if (n.endsWith(".xml") || fallback == null) fallback = data;
                }
                if (fallback != null) return fallback;
                throw new IOException("Archive .ork vide");
            }
        }
        if (raw.length > 2 && (raw[0] & 0xff) == 0x1f && (raw[1] & 0xff) == 0x8b) {
            try (InputStream gz = new GZIPInputStream(new ByteArrayInputStream(raw))) {
                return gz.readAllBytes();
            }
        }
        return raw;
    }

    // ---------------------------------------------------------------- composants externes

    private RocketComponent createExternal(Element e) {
        String tag = e.getTagName().toLowerCase(Locale.ROOT);
        switch (tag) {
            case "nosecone": {
                NoseCone n = new NoseCone(XmlUtil.text(e, "name", "Ogive"));
                common(e, n);
                n.setLength(XmlUtil.num(e, "length", 0.1));
                n.setShape(Shape.fromOpenRocket(XmlUtil.text(e, "shape", "ogive")));
                n.setShapeParameter(XmlUtil.num(e, "shapeparameter", 1.0));
                axisym(e, n);
                n.setAftRadius(XmlUtil.num(e, "aftradius", Double.NaN));
                n.setAftRadiusAuto(XmlUtil.isAuto(e, "aftradius") || Double.isNaN(n.getAftRadius()));
                n.setAftShoulder(XmlUtil.num(e, "aftshoulderlength", 0), XmlUtil.num(e, "aftshoulderradius", 0),
                        XmlUtil.num(e, "aftshoulderthickness", 0.001));
                return n;
            }
            case "bodytube": {
                BodyTube b = new BodyTube(XmlUtil.text(e, "name", "Tube"));
                common(e, b);
                b.setLength(XmlUtil.num(e, "length", 0.3));
                axisym(e, b);
                double r = XmlUtil.num(e, "radius", XmlUtil.num(e, "outerradius", Double.NaN));
                b.setRadius(r);
                boolean auto = XmlUtil.isAuto(e, "radius") || Double.isNaN(r);
                b.setForeRadiusAuto(auto);
                b.setAftRadiusAuto(auto);
                readMotorMount(e, b);
                return b;
            }
            case "transition": {
                Transition t = new Transition(XmlUtil.text(e, "name", "Transition"));
                common(e, t);
                t.setLength(XmlUtil.num(e, "length", 0.05));
                t.setShape(Shape.fromOpenRocket(XmlUtil.text(e, "shape", "conical")));
                t.setShapeParameter(XmlUtil.num(e, "shapeparameter", 0));
                axisym(e, t);
                t.setForeRadius(XmlUtil.num(e, "foreradius", Double.NaN));
                t.setAftRadius(XmlUtil.num(e, "aftradius", Double.NaN));
                t.setForeRadiusAuto(XmlUtil.isAuto(e, "foreradius") || Double.isNaN(t.getForeRadius()));
                t.setAftRadiusAuto(XmlUtil.isAuto(e, "aftradius") || Double.isNaN(t.getAftRadius()));
                t.setForeShoulder(XmlUtil.num(e, "foreshoulderlength", 0), XmlUtil.num(e, "foreshoulderradius", 0),
                        XmlUtil.num(e, "foreshoulderthickness", 0.001));
                t.setAftShoulder(XmlUtil.num(e, "aftshoulderlength", 0), XmlUtil.num(e, "aftshoulderradius", 0),
                        XmlUtil.num(e, "aftshoulderthickness", 0.001));
                return t;
            }
            default:
                return null;
        }
    }

    private void axisym(Element e, AxisymmetricComponent a) {
        a.setThickness(XmlUtil.num(e, "thickness", 0.001));
        a.setFilled("true".equalsIgnoreCase(XmlUtil.text(e, "filled", "false")));
    }

    /** Nom, matériau, surcharges de masse / CG. */
    private void common(Element e, RocketComponent c) {
        Element mat = XmlUtil.child(e, "material");
        if (mat != null) {
            c.setDensity(XmlUtil.attrDouble(mat, "density", c.getDensity()));
            c.setMaterialName(mat.getTextContent().trim());
        }
        double om = XmlUtil.num(e, "overridemass", Double.NaN);
        if (!Double.isNaN(om)) c.setMassOverride(om);
        double ocg = XmlUtil.num(e, "overridecg", Double.NaN);
        if (!Double.isNaN(ocg)) c.setCgOverride(ocg);
        String os = XmlUtil.text(e, "overridesubcomponentsmass", XmlUtil.text(e, "overridesubcomponents", "false"));
        c.setOverrideSubcomponents("true".equalsIgnoreCase(os) && !Double.isNaN(om));
    }

    private void readMotorMount(Element e, MotorMountable m) {
        Element mm = XmlUtil.child(e, "motormount");
        if (mm == null) return;
        m.setMotorMount(true);
        m.setMotorOverhang(XmlUtil.num(mm, "overhang", 0));
        Element motor = XmlUtil.child(mm, "motor");
        if (motor != null) {
            String des = XmlUtil.text(motor, "designation", null);
            String mfg = XmlUtil.text(motor, "manufacturer", "");
            if (des != null) rocket.setMotorDesignationHint((mfg + " " + des).trim());
        }
    }

    // ---------------------------------------------------------------- sous-composants

    private void parseChildren(Element e, RocketComponent parent) {
        Element subs = XmlUtil.child(e, "subcomponents");
        if (subs == null) return;
        for (Element ce : XmlUtil.children(subs)) {
            RocketComponent c = createInternal(ce, parent);
            if (c == null) continue;
            parent.addChild(c);
            position(ce, c, parent);
            if (c instanceof FinSet f) {
                f.setBodyRadius(bodyRadius(parent));
            }
            parseChildren(ce, c);
        }
    }

    private double bodyRadius(RocketComponent parent) {
        if (parent instanceof AxisymmetricComponent a) {
            double r = a.getAftRadius();
            return Double.isNaN(r) ? 0.0125 : r;
        }
        return 0.0125;
    }

    private RocketComponent createInternal(Element e, RocketComponent parent) {
        String tag = e.getTagName().toLowerCase(Locale.ROOT);
        String name = XmlUtil.text(e, "name", tag);
        RocketComponent c;
        switch (tag) {
            case "trapezoidfinset": {
                FinSet f = new FinSet(name);
                f.setCount((int) XmlUtil.num(e, "fincount", 3));
                f.setRootChord(XmlUtil.num(e, "rootchord", 0.05));
                f.setTipChord(XmlUtil.num(e, "tipchord", 0.03));
                f.setSweep(XmlUtil.num(e, "sweeplength", 0.02));
                f.setSpan(XmlUtil.num(e, "height", 0.04));
                finCommon(e, f);
                c = f;
                break;
            }
            case "ellipticalfinset": {
                FinSet f = new FinSet(name);
                f.setCount((int) XmlUtil.num(e, "fincount", 3));
                double cr = XmlUtil.num(e, "rootchord", 0.05);
                double ct = cr * (Math.PI / 2 - 1);  // trapèze de même surface
                f.setRootChord(cr);
                f.setTipChord(ct);
                f.setSweep((cr - ct) / 2);
                f.setSpan(XmlUtil.num(e, "height", 0.04));
                finCommon(e, f);
                c = f;
                break;
            }
            case "freeformfinset": {
                FinSet f = new FinSet(name);
                f.setCount((int) XmlUtil.num(e, "fincount", 3));
                freeform(e, f);
                finCommon(e, f);
                c = f;
                break;
            }
            case "tubefinset":
                rocket.warn("Ailerons tubulaires '" + name + "' ignorés (non supportés)");
                return null;
            case "innertube": {
                RingComponent r = new RingComponent(name, RingComponent.Kind.INNER_TUBE);
                double ro = XmlUtil.num(e, "outerradius", 0.0145);
                r.setOuterRadius(ro);
                r.setInnerRadius(Math.max(0, ro - XmlUtil.num(e, "thickness", 0.0008)));
                r.setLength(XmlUtil.num(e, "length", 0.1));
                readMotorMount(e, r);
                c = r;
                break;
            }
            case "centeringring":
            case "bulkhead":
            case "tubecoupler":
            case "engineblock": {
                RingComponent.Kind k = switch (tag) {
                    case "centeringring" -> RingComponent.Kind.CENTERING_RING;
                    case "bulkhead" -> RingComponent.Kind.BULKHEAD;
                    case "tubecoupler" -> RingComponent.Kind.COUPLER;
                    default -> RingComponent.Kind.ENGINE_BLOCK;
                };
                RingComponent r = new RingComponent(name, k);
                r.setLength(XmlUtil.num(e, "length", 0.003));
                double ro = XmlUtil.num(e, "outerradius", Double.NaN);
                r.setOuterAuto(Double.isNaN(ro) || XmlUtil.isAuto(e, "outerradius"));
                r.setOuterRadius(Double.isNaN(ro) ? 0 : ro);
                if (k == RingComponent.Kind.CENTERING_RING) {
                    double ri = XmlUtil.num(e, "innerradius", Double.NaN);
                    r.setInnerAuto(Double.isNaN(ri) || XmlUtil.isAuto(e, "innerradius"));
                    r.setInnerRadius(Double.isNaN(ri) ? 0 : ri);
                } else if (k == RingComponent.Kind.COUPLER || k == RingComponent.Kind.ENGINE_BLOCK) {
                    double t = XmlUtil.num(e, "thickness", 0.001);
                    r.setInnerRadius(Double.isNaN(ro) ? 0 : Math.max(0, ro - t));
                    // Rayon intérieur recalculé après résolution du rayon extérieur "auto"
                    pendingThickness.add(new Object[]{r, t});
                }
                c = r;
                break;
            }
            case "launchlug": {
                RingComponent r = new RingComponent(name, RingComponent.Kind.LAUNCH_LUG);
                double ro = XmlUtil.num(e, "radius", 0.003);
                r.setOuterRadius(ro);
                r.setInnerRadius(Math.max(0, ro - XmlUtil.num(e, "thickness", 0.0005)));
                r.setLength(XmlUtil.num(e, "length", 0.03));
                c = r;
                break;
            }
            case "masscomponent": {
                c = new MassObject(name, "Masse", XmlUtil.num(e, "mass", 0),
                        XmlUtil.num(e, "packedlength", 0.02), XmlUtil.num(e, "packedradius", 0.01));
                break;
            }
            case "parachute": {
                double d = XmlUtil.num(e, "diameter", 0.3);
                double surf = matDensity(e, "material", 0.067);
                double lineDens = matDensity(e, "linematerial", 0.0005);
                double lines = XmlUtil.num(e, "linecount", 6) * XmlUtil.num(e, "linelength", 0.3);
                double m = Math.PI * d * d / 4 * surf + lines * lineDens;
                c = new MassObject(name, "Parachute", m, XmlUtil.num(e, "packedlength", 0.03),
                        XmlUtil.num(e, "packedradius", 0.01));
                break;
            }
            case "streamer": {
                double m = XmlUtil.num(e, "striplength", 0.5) * XmlUtil.num(e, "stripwidth", 0.05)
                        * matDensity(e, "material", 0.05);
                c = new MassObject(name, "Banderole", m, XmlUtil.num(e, "packedlength", 0.03),
                        XmlUtil.num(e, "packedradius", 0.01));
                break;
            }
            case "shockcord": {
                double m = XmlUtil.num(e, "cordlength", 0.5) * matDensity(e, "material", 0.003);
                c = new MassObject(name, "Sangle", m, XmlUtil.num(e, "packedlength", 0.02),
                        XmlUtil.num(e, "packedradius", 0.008));
                break;
            }
            case "railbutton": {
                int n = (int) XmlUtil.num(e, "instancecount", 2);
                c = new MassObject(name, "Patin rail", 0.002 * n, 0.01, 0.005);
                break;
            }
            default:
                // Composant inconnu : on conserve au moins sa masse surchargée
                double om = XmlUtil.num(e, "overridemass", Double.NaN);
                if (!Double.isNaN(om)) {
                    c = new MassObject(name, "Masse", om, XmlUtil.num(e, "length", 0.02), 0.01);
                    rocket.warn("Composant '" + tag + "' importé comme masse ponctuelle");
                    break;
                }
                if (!tag.equals("name") && !tag.equals("comment")) rocket.warn("Composant '" + tag + "' ignoré");
                return null;
        }
        common(e, c);
        // Les composants de type MassObject ne doivent pas récupérer de densité volumique
        return c;
    }

    private final List<Object[]> pendingThickness = new ArrayList<>();

    private static double matDensity(Element e, String tag, double def) {
        Element m = XmlUtil.child(e, tag);
        return m == null ? def : XmlUtil.attrDouble(m, "density", def);
    }

    private void finCommon(Element e, FinSet f) {
        f.setThickness(XmlUtil.num(e, "thickness", 0.003));
        f.setCantDeg(XmlUtil.num(e, "cant", 0));
        String cs = XmlUtil.text(e, "crosssection", "square").toLowerCase(Locale.ROOT);
        f.setCrossSection(cs.startsWith("air") ? FinSet.CrossSection.AIRFOIL
                : cs.startsWith("round") ? FinSet.CrossSection.ROUNDED : FinSet.CrossSection.SQUARE);
    }

    /** Aileron libre : conversion en trapèze équivalent (surface, envergure, emplanture). */
    private void freeform(Element e, FinSet f) {
        Element pts = XmlUtil.child(e, "finpoints");
        List<double[]> p = new ArrayList<>();
        for (Element pt : XmlUtil.children(pts))
            p.add(new double[]{XmlUtil.attrDouble(pt, "x", 0), XmlUtil.attrDouble(pt, "y", 0)});
        if (p.size() < 3) {
            f.setRootChord(0.05);
            f.setTipChord(0.03);
            f.setSpan(0.04);
            return;
        }
        double area = 0, maxY = 0, xMaxY = 0;
        for (int i = 0; i < p.size(); i++) {
            double[] a = p.get(i), b = p.get((i + 1) % p.size());
            area += a[0] * b[1] - b[0] * a[1];
            if (a[1] > maxY) { maxY = a[1]; xMaxY = a[0]; }
        }
        area = Math.abs(area) / 2;
        double root = p.get(p.size() - 1)[0] - p.get(0)[0];
        if (root <= 0) root = 0.05;
        double span = Math.max(maxY, 1e-3);
        double tip = Math.max(0, 2 * area / span - root);
        f.setRootChord(root);
        f.setTipChord(tip);
        f.setSpan(span);
        f.setSweep(Math.max(0, xMaxY - p.get(0)[0]));
    }

    /** Résolution de la position axiale relative au parent. */
    private void position(Element e, RocketComponent c, RocketComponent parent) {
        String method = "top";
        double v = 0;
        Element ax = XmlUtil.child(e, "axialoffset");
        Element pos = XmlUtil.child(e, "position");
        if (ax != null) {
            method = ax.getAttribute("method");
            v = XmlUtil.parseNum(ax.getTextContent(), 0);
        } else if (pos != null) {
            method = pos.getAttribute("type");
            v = XmlUtil.parseNum(pos.getTextContent(), 0);
        }
        double pTop = parent.getXTop(), pLen = parent.getLength(), len = c.getLength();
        double x;
        switch (method == null ? "top" : method.toLowerCase(Locale.ROOT)) {
            case "middle": x = pTop + (pLen - len) / 2 + v; break;
            case "bottom": x = pTop + pLen - len + v; break;
            case "absolute": x = v; break;
            case "after": x = pTop + pLen + v; break;
            default: x = pTop + v;
        }
        c.setXTop(x);
    }

    // ---------------------------------------------------------------- rayons "auto"

    private void resolveAutoRadii() {
        List<RocketComponent> s = rocket.getSections();
        for (int pass = 0; pass < 3; pass++) {
            for (int i = 0; i < s.size(); i++) {
                if (!(s.get(i) instanceof AxisymmetricComponent a)) continue;
                double prevAft = i > 0 && s.get(i - 1) instanceof AxisymmetricComponent p ? p.getAftRadius() : Double.NaN;
                double nextFore = i + 1 < s.size() && s.get(i + 1) instanceof AxisymmetricComponent n
                        ? n.getForeRadius() : Double.NaN;
                if (a instanceof BodyTube b && (b.isAftRadiusAuto() || Double.isNaN(b.getRadius()))) {
                    double r = !Double.isNaN(prevAft) && prevAft > 0 ? prevAft : nextFore;
                    if (!Double.isNaN(r) && r > 0) b.setRadius(r);
                } else {
                    if (a.isForeRadiusAuto() && !(a instanceof NoseCone) && !Double.isNaN(prevAft)) a.setForeRadius(prevAft);
                    if (a.isAftRadiusAuto() && !Double.isNaN(nextFore) && nextFore > 0) a.setAftRadius(nextFore);
                }
            }
        }
        for (RocketComponent c : s) {
            if (c instanceof AxisymmetricComponent a) {
                if (Double.isNaN(a.getForeRadius())) a.setForeRadius(c instanceof NoseCone ? 0 : 0.0125);
                if (Double.isNaN(a.getAftRadius()) || a.getAftRadius() <= 0) {
                    a.setAftRadius(0.0125);
                    rocket.warn("Rayon de '" + c.getName() + "' indéterminé : 12,5 mm utilisés");
                }
                if (c instanceof BodyTube b) b.setRadius(b.getAftRadius());
            }
        }
        // Composants internes
        for (RocketComponent c : rocket.getAllComponents()) {
            if (c instanceof FinSet f) f.setBodyRadius(rocket.bodyRadiusAt(f.getXTop() + 1e-6));
            if (!(c instanceof RingComponent r)) continue;
            double parentInner = innerRadiusOf(r.getParent());
            if (r.isOuterAuto()) r.setOuterRadius(parentInner);
            if (r.getKind() == RingComponent.Kind.CENTERING_RING && r.isInnerAuto())
                r.setInnerRadius(findInnerTubeRadius(r));
        }
        for (Object[] pt : pendingThickness) {
            RingComponent r = (RingComponent) pt[0];
            r.setInnerRadius(Math.max(0, r.getOuterRadius() - (double) pt[1]));
        }
    }

    private static double innerRadiusOf(RocketComponent p) {
        if (p instanceof BodyTube b) return b.getInnerRadius();
        if (p instanceof RingComponent r) return r.getInnerRadius();
        if (p instanceof AxisymmetricComponent a) return Math.max(0, a.getAftRadius() - a.getThickness());
        return 0.01;
    }

    /** Rayon extérieur du tube interne voisin (porte-moteur) pour une bague "auto". */
    private static double findInnerTubeRadius(RingComponent ring) {
        RocketComponent p = ring.getParent();
        if (p == null) return 0;
        double best = 0;
        for (RocketComponent sib : p.getChildren()) {
            if (sib instanceof RingComponent t && t.getKind() == RingComponent.Kind.INNER_TUBE) {
                boolean overlap = ring.getXTop() <= t.getXBottom() && ring.getXBottom() >= t.getXTop();
                if (overlap) best = Math.max(best, t.getOuterRadius());
            }
        }
        return best;
    }
}
