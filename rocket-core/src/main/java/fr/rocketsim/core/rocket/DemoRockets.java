package fr.rocketsim.core.rocket;

import static fr.rocketsim.core.i18n.I18n.tr;

/**
 * Demonstration rockets built in code (usable without an .ork file).
 */
public final class DemoRockets {
    private DemoRockets() { }

    /**
     * Typical finless TVC rocket, Ø 54 mm, 0.60 m, ~0.6 kg at lift-off, 29 mm long-burn motor.
     * Aerodynamically unstable (CP ahead of CG).
     */
    public static Rocket tvcNoFins() {
        Rocket r = new Rocket();
        r.setName(tr("demo.rocket"));
        double R = 0.027;

        NoseCone nose = new NoseCone(tr("demo.nose"));
        nose.setShape(Shape.OGIVE);
        nose.setShapeParameter(1.0);
        nose.setLength(0.14);
        nose.setAftRadius(R);
        nose.setThickness(0.0012);
        nose.setDensity(1050);          // 3D-printed PLA (shell)
        nose.setMaterialName("PLA");
        nose.setAftShoulder(0.03, R - 0.0012, 0.0012);
        nose.setXTop(0);
        r.addSection(nose);

        BodyTube body = new BodyTube(tr("demo.body"));
        body.setRadius(R);
        body.setThickness(0.0015);
        body.setLength(0.46);
        body.setDensity(800);           // spiral-wound cardboard
        body.setMaterialName("Carton");
        body.setXTop(0.14);
        r.addSection(body);

        // Avionics and battery placed forward to move the CG aft as little as possible
        MassObject avionics = new MassObject(tr("demo.avionics"), "avionics", 0.080, 0.07, 0.02);
        avionics.setXTop(0.15);
        body.addChild(avionics);
        MassObject battery = new MassObject(tr("demo.battery"), "battery", 0.060, 0.03, 0.015);
        battery.setXTop(0.11);
        nose.addChild(battery);
        MassObject ballast = new MassObject(tr("demo.ballast"), "ballast", 0.150, 0.02, 0.018);
        ballast.setXTop(0.09);
        nose.addChild(ballast);
        MassObject chute = new MassObject(tr("demo.chute"), "parachute", 0.045, 0.06, 0.02);
        chute.setXTop(0.25);
        body.addChild(chute);
        MassObject mount = new MassObject(tr("demo.tvcMount"), "tvc", 0.060, 0.06, 0.02);
        mount.setXTop(0.47);
        body.addChild(mount);

        RingComponent mmt = new RingComponent(tr("demo.mmt"), RingComponent.Kind.INNER_TUBE);
        mmt.setOuterRadius(0.0152);
        mmt.setInnerRadius(0.0146);
        mmt.setLength(0.10);
        mmt.setDensity(800);
        mmt.setXTop(0.14 + 0.46 - 0.10);
        mmt.setMotorMount(true);
        mmt.setMotorOverhang(0.0);
        body.addChild(mmt);
        return r;
    }
}
