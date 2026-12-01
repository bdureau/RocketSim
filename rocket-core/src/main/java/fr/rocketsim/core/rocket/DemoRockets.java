package fr.rocketsim.core.rocket;

/**
 * Fusées de démonstration construites par code (utilisables sans fichier .ork).
 */
public final class DemoRockets {
    private DemoRockets() { }

    /**
     * Fusée TVC typique sans ailerons, Ø 54 mm, 0,60 m, ~0,6 kg au décollage, moteur 29 mm Long Burn.
     * Aérodynamiquement instable (CP devant le CG).
     */
    public static Rocket tvcNoFins() {
        Rocket r = new Rocket();
        r.setName("Démo TVC sans ailerons (Ø54)");
        double R = 0.027;

        NoseCone nose = new NoseCone("Ogive tangente");
        nose.setShape(Shape.OGIVE);
        nose.setShapeParameter(1.0);
        nose.setLength(0.14);
        nose.setAftRadius(R);
        nose.setThickness(0.0012);
        nose.setDensity(1050);          // PLA imprimé (coque)
        nose.setMaterialName("PLA");
        nose.setAftShoulder(0.03, R - 0.0012, 0.0012);
        nose.setXTop(0);
        r.addSection(nose);

        BodyTube body = new BodyTube("Tube principal");
        body.setRadius(R);
        body.setThickness(0.0015);
        body.setLength(0.46);
        body.setDensity(800);           // carton spiralé
        body.setMaterialName("Carton");
        body.setXTop(0.14);
        r.addSection(body);

        // Avionique et batterie placées en avant pour reculer le moins possible le CG
        MassObject avionics = new MassObject("Ordinateur de vol + IMU", "Avionique", 0.080, 0.07, 0.02);
        avionics.setXTop(0.15);
        body.addChild(avionics);
        MassObject battery = new MassObject("Batterie LiPo 2S", "Batterie", 0.060, 0.03, 0.015);
        battery.setXTop(0.11);
        nose.addChild(battery);
        MassObject ballast = new MassObject("Lest d'ogive", "Lest", 0.150, 0.02, 0.018);
        ballast.setXTop(0.09);
        nose.addChild(ballast);
        MassObject chute = new MassObject("Parachute 60 cm + sangle", "Parachute", 0.045, 0.06, 0.02);
        chute.setXTop(0.25);
        body.addChild(chute);
        MassObject mount = new MassObject("Cardan TVC + 2 servos", "TVC", 0.060, 0.06, 0.02);
        mount.setXTop(0.47);
        body.addChild(mount);

        RingComponent mmt = new RingComponent("Porte-moteur 29 mm", RingComponent.Kind.INNER_TUBE);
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
