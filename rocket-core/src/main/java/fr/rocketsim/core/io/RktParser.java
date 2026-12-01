package fr.rocketsim.core.io;

import fr.rocketsim.core.rocket.AxisymmetricComponent;
import fr.rocketsim.core.rocket.BodyTube;
import fr.rocketsim.core.rocket.FinSet;
import fr.rocketsim.core.rocket.MassObject;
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

/**
 * Parseur RockSim (.rkt, XML). Unités RockSim : longueurs en mm, masses en g.
 * <p>
 * Ordre des étages : Stage3Parts (étage supérieur, contient l'ogive), puis
 * Stage2Parts et Stage1Parts. Modes de positionnement (LocationMode) :
 * 0 = depuis l'avant du parent, 1 = absolu depuis la pointe, 2 = depuis l'arrière du parent.
 * <p>
 * Masses : la valeur "KnownMass" est utilisée quand une surcharge est demandée
 * (MassOverride/UseKnownMass), sinon "CalcMass" fournie par RockSim, sinon la
 * masse est recalculée depuis la géométrie et la densité.
 */
public final class RktParser {
    private static final double MM = 1e-3;
    private static final double G = 1e-3;
    private Rocket rocket;

    public static Rocket parse(InputStream in, String sourceName) throws IOException {
        return new RktParser().doParse(in.readAllBytes(), sourceName);
    }

    private Rocket doParse(byte[] raw, String src) throws IOException {
        Document doc = XmlUtil.parse(new ByteArrayInputStream(raw));
        Element root = doc.getDocumentElement();
        if (!root.getTagName().equalsIgnoreCase("RockSimDocument"))
            throw new IOException("Document RockSim attendu (racine <RockSimDocument>)");
        Element design = XmlUtil.child(XmlUtil.child(root, "DesignInformation"), "RocketDesign");
        if (design == null) throw new IOException("<RocketDesign> introuvable");
        rocket = new Rocket();
        rocket.setSourceFile(src);
        rocket.setName(XmlUtil.text(design, "Name", "Fusée RockSim"));
        double cursor = 0;
        int stages = 0;
        for (String st : new String[]{"Stage3Parts", "Stage2Parts", "Stage1Parts"}) {
            Element parts = XmlUtil.child(design, st);
            if (parts == null || XmlUtil.children(parts).isEmpty()) continue;
            stages++;
            for (Element e : XmlUtil.children(parts)) {
                RocketComponent c = external(e);
                if (c == null) continue;
                c.setXTop(cursor);
                cursor += c.getLength();
                rocket.addSection(c);
                attached(e, c);
            }
        }
        if (stages > 1) rocket.warn(stages + " étages RockSim : simulés comme un seul corps.");
        if (rocket.getSections().isEmpty()) throw new IOException("Aucun composant RockSim exploitable");
        resolveRadii();
        return rocket;
    }

    private RocketComponent external(Element e) {
        String tag = e.getTagName();
        switch (tag) {
            case "NoseCone": {
                NoseCone n = new NoseCone(XmlUtil.text(e, "Name", "Ogive"));
                n.setLength(XmlUtil.num(e, "Len", 100) * MM);
                n.setAftRadius(XmlUtil.num(e, "BaseDia", 25) * MM / 2);
                n.setThickness(XmlUtil.num(e, "WallThickness", 1) * MM);
                n.setShape(Shape.fromRockSim((int) XmlUtil.num(e, "ShapeCode", 1)));
                n.setShapeParameter(XmlUtil.num(e, "ShapeParameter", 1));
                n.setAftShoulder(XmlUtil.num(e, "ShoulderLen", 0) * MM, XmlUtil.num(e, "ShoulderOD", 0) * MM / 2, 0.001);
                n.setFilled(XmlUtil.num(e, "ConstructionType", 0) == 0 && XmlUtil.num(e, "WallThickness", 1) <= 0);
                massAndMaterial(e, n);
                return n;
            }
            case "BodyTube": {
                BodyTube b = new BodyTube(XmlUtil.text(e, "Name", "Tube"));
                b.setLength(XmlUtil.num(e, "Len", 300) * MM);
                double od = XmlUtil.num(e, "OD", 25) * MM;
                double id = XmlUtil.num(e, "ID", od / MM - 1) * MM;
                b.setRadius(od / 2);
                b.setThickness(Math.max(1e-4, (od - id) / 2));
                if (XmlUtil.num(e, "IsMotorMount", 0) == 1) {
                    b.setMotorMount(true);
                    b.setMotorOverhang(XmlUtil.num(e, "EngineOverhang", 0) * MM);
                }
                massAndMaterial(e, b);
                return b;
            }
            case "Transition": {
                Transition t = new Transition(XmlUtil.text(e, "Name", "Transition"));
                t.setLength(XmlUtil.num(e, "Len", 30) * MM);
                t.setForeRadius(XmlUtil.num(e, "FrontDia", 25) * MM / 2);
                t.setAftRadius(XmlUtil.num(e, "RearDia", 25) * MM / 2);
                t.setThickness(XmlUtil.num(e, "WallThickness", 1) * MM);
                t.setShape(Shape.fromRockSim((int) XmlUtil.num(e, "ShapeCode", 0)));
                t.setShapeParameter(XmlUtil.num(e, "ShapeParameter", 0));
                massAndMaterial(e, t);
                return t;
            }
            default:
                return null;
        }
    }

    private void attached(Element e, RocketComponent parent) {
        Element ap = XmlUtil.child(e, "AttachedParts");
        if (ap == null) return;
        for (Element ce : XmlUtil.children(ap)) {
            RocketComponent c = internal(ce, parent);
            if (c == null) continue;
            parent.addChild(c);
            position(ce, c, parent);
            attached(ce, c);
        }
    }

    private RocketComponent internal(Element e, RocketComponent parent) {
        String tag = e.getTagName();
        String name = XmlUtil.text(e, "Name", tag);
        RocketComponent c;
        switch (tag) {
            case "FinSet": {
                FinSet f = new FinSet(name);
                f.setCount((int) XmlUtil.num(e, "FinCount", 3));
                f.setRootChord(XmlUtil.num(e, "RootChord", 50) * MM);
                f.setTipChord(XmlUtil.num(e, "TipChord", 30) * MM);
                f.setSpan(XmlUtil.num(e, "SemiSpan", 40) * MM);
                f.setSweep(XmlUtil.num(e, "SweepDistance", 20) * MM);
                f.setThickness(XmlUtil.num(e, "Thickness", 3) * MM);
                f.setCantDeg(Math.toDegrees(XmlUtil.num(e, "CantAngle", 0)));
                int shape = (int) XmlUtil.num(e, "ShapeCode", 0);
                if (shape == 1) { // elliptique -> trapèze équivalent
                    double cr = f.getRootChord(), ct = cr * (Math.PI / 2 - 1);
                    f.setTipChord(ct);
                    f.setSweep((cr - ct) / 2);
                }
                int section = (int) XmlUtil.num(e, "FinishCode", 0);
                f.setCrossSection(section == 0 ? FinSet.CrossSection.SQUARE : FinSet.CrossSection.ROUNDED);
                c = f;
                break;
            }
            case "CustomFinSet": {
                FinSet f = new FinSet(name);
                f.setCount((int) XmlUtil.num(e, "FinCount", 3));
                f.setRootChord(XmlUtil.num(e, "RootChord", 50) * MM);
                f.setTipChord(XmlUtil.num(e, "TipChord", 20) * MM);
                f.setSpan(XmlUtil.num(e, "SemiSpan", 40) * MM);
                f.setSweep(XmlUtil.num(e, "SweepDistance", 20) * MM);
                f.setThickness(XmlUtil.num(e, "Thickness", 3) * MM);
                rocket.warn("Aileron personnalisé '" + name + "' approximé par un trapèze");
                c = f;
                break;
            }
            case "BodyTube": { // tube interne / porte-moteur
                RingComponent r = new RingComponent(name, RingComponent.Kind.INNER_TUBE);
                double od = XmlUtil.num(e, "OD", 29) * MM;
                double id = XmlUtil.num(e, "ID", od / MM - 1) * MM;
                r.setOuterRadius(od / 2);
                r.setInnerRadius(id / 2);
                r.setLength(XmlUtil.num(e, "Len", 100) * MM);
                if (XmlUtil.num(e, "IsMotorMount", 0) == 1) {
                    r.setMotorMount(true);
                    r.setMotorOverhang(XmlUtil.num(e, "EngineOverhang", 0) * MM);
                }
                c = r;
                break;
            }
            case "Ring": {
                int usage = (int) XmlUtil.num(e, "UsageCode", 0);
                RingComponent.Kind k = usage == 1 ? RingComponent.Kind.BULKHEAD
                        : usage == 2 ? RingComponent.Kind.ENGINE_BLOCK : usage == 4 ? RingComponent.Kind.COUPLER
                        : RingComponent.Kind.CENTERING_RING;
                RingComponent r = new RingComponent(name, k);
                r.setOuterRadius(XmlUtil.num(e, "OD", 25) * MM / 2);
                r.setInnerRadius(XmlUtil.num(e, "ID", 0) * MM / 2);
                r.setLength(XmlUtil.num(e, "Len", 3) * MM);
                c = r;
                break;
            }
            case "LaunchLug": {
                RingComponent r = new RingComponent(name, RingComponent.Kind.LAUNCH_LUG);
                r.setOuterRadius(XmlUtil.num(e, "OD", 5) * MM / 2);
                r.setInnerRadius(XmlUtil.num(e, "ID", 4) * MM / 2);
                r.setLength(XmlUtil.num(e, "Len", 30) * MM);
                c = r;
                break;
            }
            case "MassObject":
            case "Parachute":
            case "Streamer": {
                String label = tag.equals("Parachute") ? "Parachute" : tag.equals("Streamer") ? "Banderole" : "Masse";
                double m = XmlUtil.num(e, "KnownMass", XmlUtil.num(e, "CalcMass", 0)) * G;
                c = new MassObject(name, label, m, XmlUtil.num(e, "Len", 20) * MM,
                        Math.max(XmlUtil.num(e, "Dia", 15), 5) * MM / 2);
                break;
            }
            default:
                rocket.warn("Composant RockSim '" + tag + "' ignoré");
                return null;
        }
        if (!(c instanceof MassObject)) massAndMaterial(e, c);
        return c;
    }

    /** Masse : surcharge éventuelle + densité (g/cm³ ou kg/m³ selon l'export RockSim). */
    private void massAndMaterial(Element e, RocketComponent c) {
        double dens = XmlUtil.num(e, "Density", Double.NaN);
        if (!Double.isNaN(dens) && dens > 0) {
            int type = (int) XmlUtil.num(e, "DensityType", 0);
            if (type == 0) c.setDensity(dens < 30 ? dens * 1000 : dens);
            else c.setDensity(dens);
        }
        c.setMaterialName(XmlUtil.text(e, "Material", ""));
        boolean override = XmlUtil.num(e, "MassOverride", XmlUtil.num(e, "UseKnownMass", 0)) == 1;
        double known = XmlUtil.num(e, "KnownMass", 0) * G;
        double calc = XmlUtil.num(e, "CalcMass", 0) * G;
        if (override && known > 0) c.setMassOverride(known);
        else if (calc > 0 && Double.isNaN(dens)) c.setMassOverride(calc);
        if (XmlUtil.num(e, "UseKnownCG", 0) == 1) {
            double cg = XmlUtil.num(e, "KnownCG", Double.NaN);
            if (!Double.isNaN(cg)) c.setCgOverride(cg * MM);
        }
    }

    private void position(Element e, RocketComponent c, RocketComponent parent) {
        double xb = XmlUtil.num(e, "Xb", 0) * MM;
        int mode = (int) XmlUtil.num(e, "LocationMode", 0);
        switch (mode) {
            case 1: c.setXTop(xb); break;
            case 2: c.setXTop(parent.getXBottom() - c.getLength() - xb); break;
            default: c.setXTop(parent.getXTop() + xb);
        }
        if (c instanceof FinSet f && parent instanceof AxisymmetricComponent a)
            f.setBodyRadius(a.getAftRadius());
    }

    private void resolveRadii() {
        List<RocketComponent> all = new ArrayList<>(rocket.getAllComponents());
        for (RocketComponent c : all) {
            if (c instanceof FinSet f) f.setBodyRadius(rocket.bodyRadiusAt(f.getXTop() + 1e-6));
        }
    }
}
