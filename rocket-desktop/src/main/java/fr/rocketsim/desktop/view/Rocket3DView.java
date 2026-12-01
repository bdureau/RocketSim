package fr.rocketsim.desktop.view;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.math.Quaternion;
import fr.rocketsim.core.math.Vec3;
import fr.rocketsim.core.rocket.AxisymmetricComponent;
import fr.rocketsim.core.rocket.FinSet;
import fr.rocketsim.core.rocket.NoseCone;
import fr.rocketsim.core.rocket.Rocket;
import fr.rocketsim.core.rocket.RocketComponent;
import fr.rocketsim.core.sim.TelemetryFrame;
import fr.rocketsim.core.sim.Vehicle;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Box;
import javafx.scene.shape.MeshView;
import javafx.scene.transform.Affine;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;

/**
 * Vue 3D interactive : fusée importée orientée par le quaternion simulé,
 * cardan TVC et gouvernes animés, vecteurs Poussée (rouge), Portance au CP
 * (bleu) et Vitesse air (vert). Glisser = orbiter, molette = zoom.
 * <p>
 * Repère d'affichage JavaFX (x droite, y bas, z profondeur) ; le repère
 * inertiel ENU est projeté par (E, N, U) → (x, z, -y).
 */
public final class Rocket3DView extends StackPane {
    private static final double SCALE = 450;       // pixels par mètre
    private static final double ARROW_W = 0.16;    // échelle transversale des flèches

    private final Group world = new Group();
    private final Group rocketRoot = new Group();     // repère corps
    private final Affine rocketPose = new Affine();
    private final Group motorNode = new Group();
    private final Affine motorPose = new Affine();
    private final Group[] finNodes = new Group[4];
    private final Affine[] finPose = new Affine[4];
    private final Group thrustArrow = MeshFactory.arrow(Color.web("#e53935"));
    private final Group liftArrow = MeshFactory.arrow(Color.web("#1e88e5"));
    private final Group velArrow = MeshFactory.arrow(Color.web("#43a047"));
    private final Affine thrustPose = new Affine(), liftPose = new Affine(), velPose = new Affine();
    private final Label hud = new Label();
    private final Rotate camYaw = new Rotate(-30, Rotate.Y_AXIS);
    private final Rotate camPitch = new Rotate(-12, Rotate.X_AXIS);
    private final Translate camDist = new Translate(0, 0, -900);
    private double dragX, dragY;

    private Vehicle vehicle;
    private double pivotX, motorAftX, finCpX;

    public Rocket3DView() {
        Group cameraRig = new Group();
        PerspectiveCamera cam = new PerspectiveCamera(true);
        cam.setNearClip(1);
        cam.setFarClip(20000);
        cam.setFieldOfView(35);
        cam.getTransforms().addAll(camYaw, camPitch, camDist);
        cameraRig.getChildren().add(cam);

        // Sol / repères (fixes dans le repère inertiel)
        Group ground = new Group();
        for (int i = -6; i <= 6; i++) {
            Box l1 = new Box(1200, 0.6, 0.6);
            l1.setTranslateZ(i * 100);
            l1.setTranslateY(260);
            Box l2 = new Box(0.6, 0.6, 1200);
            l2.setTranslateX(i * 100);
            l2.setTranslateY(260);
            l1.setMaterial(MeshFactory.material(Color.gray(0.55)));
            l2.setMaterial(MeshFactory.material(Color.gray(0.55)));
            ground.getChildren().addAll(l1, l2);
        }
        Box vertical = new Box(0.8, 520, 0.8);
        vertical.setMaterial(MeshFactory.material(Color.web("#ffb300", 0.6)));
        // Axes cardinaux
        Box east = new Box(120, 2, 2);
        east.setTranslateX(60);
        east.setTranslateY(260);
        east.setMaterial(MeshFactory.material(Color.web("#e53935")));
        Box north = new Box(2, 2, 120);
        north.setTranslateZ(60);
        north.setTranslateY(260);
        north.setMaterial(MeshFactory.material(Color.web("#43a047")));
        ground.getChildren().addAll(vertical, east, north);

        rocketRoot.getTransforms().add(rocketPose);
        thrustArrow.getTransforms().add(thrustPose);
        liftArrow.getTransforms().add(liftPose);
        velArrow.getTransforms().add(velPose);
        Group scaled = new Group(rocketRoot);
        scaled.getTransforms().add(new Scale(SCALE, SCALE, SCALE));
        world.getChildren().addAll(ground, scaled, cameraRig);

        AmbientLight amb = new AmbientLight(Color.gray(0.45));
        PointLight sun = new PointLight(Color.WHITE);
        sun.setTranslateX(-600);
        sun.setTranslateY(-800);
        sun.setTranslateZ(-700);
        world.getChildren().addAll(amb, sun);

        SubScene sub = new SubScene(world, 800, 600, true, SceneAntialiasing.BALANCED);
        sub.setFill(Color.web("#14202e"));
        sub.setCamera(cam);
        sub.widthProperty().bind(widthProperty());
        sub.heightProperty().bind(heightProperty());
        sub.setOnMousePressed(e -> { dragX = e.getSceneX(); dragY = e.getSceneY(); });
        sub.setOnMouseDragged(e -> {
            camYaw.setAngle(camYaw.getAngle() + (e.getSceneX() - dragX) * 0.3);
            camPitch.setAngle(Math.max(-85, Math.min(85, camPitch.getAngle() - (e.getSceneY() - dragY) * 0.3)));
            dragX = e.getSceneX();
            dragY = e.getSceneY();
        });
        sub.setOnScroll(e -> camDist.setZ(Math.min(-150, Math.max(-6000, camDist.getZ() + e.getDeltaY() * 1.5))));

        hud.getStyleClass().add("hud");
        Label lThrust = new Label("■ " + tr("ui.3d.legend.thrust"));
        Label lLift = new Label("■ " + tr("ui.3d.legend.lift"));
        Label lVel = new Label("■ " + tr("ui.3d.legend.velocity"));
        lThrust.setStyle("-fx-text-fill: #ef5350;");
        lLift.setStyle("-fx-text-fill: #42a5f5;");
        lVel.setStyle("-fx-text-fill: #66bb6a;");
        HBox legend = new HBox(14, lThrust, lLift, lVel);
        legend.getStyleClass().add("hud-legend");
        legend.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        VBox overlay = new VBox(6, hud, legend);
        overlay.setPadding(new Insets(10));
        overlay.setPickOnBounds(false);
        overlay.setMouseTransparent(true);
        StackPane.setAlignment(overlay, Pos.TOP_LEFT);
        Pane holder = new Pane(sub);
        getChildren().addAll(holder, overlay);
        setMinSize(300, 200);
    }

    /** Construit le modèle 3D à partir de la géométrie importée. */
    public void setVehicle(Vehicle v) {
        this.vehicle = v;
        rocketRoot.getChildren().clear();
        if (v == null) return;
        Rocket r = v.getRocket();
        Color bodyColor = Color.web("#eceff1"), noseColor = Color.web("#ef6c00"), finColor = Color.web("#455a64");
        for (RocketComponent c : r.getSections()) {
            if (!(c instanceof AxisymmetricComponent a)) continue;
            int n = 24;
            double[] xs = new double[n + 1], rs = new double[n + 1];
            for (int i = 0; i <= n; i++) {
                double xl = a.getLength() * i / n;
                xs[i] = -(c.getXTop() + xl);
                rs[i] = a.radiusAt(xl);
            }
            rocketRoot.getChildren().add(MeshFactory.revolve(xs, rs, 32, c instanceof NoseCone ? noseColor : bodyColor));
        }
        // Culot (disque arrière)
        double L = r.getLength(), rAft = r.bodyRadiusAt(L - 1e-6);
        rocketRoot.getChildren().add(MeshFactory.revolve(new double[]{-L, -L}, new double[]{rAft, 0}, 32, Color.gray(0.3)));
        // Ailerons fixes
        for (FinSet f : r.getFinSets()) {
            for (int k = 0; k < f.getCount(); k++) {
                MeshView fin = MeshFactory.finPlate(-f.getXTop(), f.getRootChord(), f.getTipChord(), f.getSweep(),
                        f.getSpan(), f.getBodyRadius(), Math.max(f.getThickness(), 0.002), finColor);
                fin.getTransforms().add(new Rotate(360.0 * k / f.getCount(), Rotate.X_AXIS));
                rocketRoot.getChildren().add(fin);
            }
        }
        // Moteur (animé autour du pivot)
        motorAftX = v.getMassModel().getMotorAftX();
        double motorTop = v.getMassModel().getMotorTopX();
        pivotX = v.pivotX();
        double rm = v.getMotor().getDiameter() / 2;
        motorNode.getChildren().setAll(
                MeshFactory.cylinderX(-motorTop, -motorAftX, rm, 20, Color.web("#8d6e63")),
                MeshFactory.revolve(new double[]{-motorAftX, -motorAftX - 0.012, -motorAftX - 0.012},
                        new double[]{rm * 0.5, rm * 0.85, 0}, 20, Color.web("#37474f")));
        motorNode.getTransforms().setAll(motorPose);
        rocketRoot.getChildren().add(motorNode);
        // Gouvernes actives
        if (v.getMode().hasFins()) {
            var fc = v.getFins();
            double rb = Math.max(r.bodyRadiusAt(fc.leadingEdgeX + 1e-6), r.getReferenceRadius() * 0.5);
            finCpX = fc.centerOfPressureX();
            double[] rollDeg = {0, 90, 180, 270};
            for (int i = 0; i < 4; i++) {
                MeshView fin = MeshFactory.finPlate(-fc.leadingEdgeX, fc.rootChord, fc.tipChord, fc.sweep, fc.span,
                        rb, Math.max(fc.thickness, 0.002), Color.web("#00acc1"));
                finPose[i] = new Affine();
                fin.getTransforms().add(finPose[i]);
                finNodes[i] = new Group(fin);
                finNodes[i].getTransforms().setAll(new Rotate(rollDeg[i], Rotate.X_AXIS));
                rocketRoot.getChildren().add(finNodes[i]);
            }
        } else {
            for (int i = 0; i < 4; i++) finNodes[i] = null;
        }
        rocketRoot.getChildren().addAll(thrustArrow, liftArrow, velArrow);
        double cg = v.getMassModel().at(0).cgX();
        rocketPose.setToTransform(fxPose(Quaternion.fromTwoVectors(Vec3.X, Vec3.Z), cg));
        hud.setText(tr("ui.3d.model", r.getName(), cg * 1000));
        thrustArrow.setVisible(false);
        liftArrow.setVisible(false);
        velArrow.setVisible(false);
    }

    /** Matrice d'affichage : FX = C·R(q)·(p + x_cg·x̂). */
    private static Affine fxPose(Quaternion q, double xcg) {
        double[] m = q.toMatrix();   // R corps→ENU
        // C : (E, N, U) -> (x, -U→y, N→z)
        double[] c = new double[9];
        for (int j = 0; j < 3; j++) {
            c[j] = m[j];               // E
            c[3 + j] = -m[6 + j];      // -U
            c[6 + j] = m[3 + j];       // N
        }
        double tx = c[0] * xcg, ty = c[3] * xcg, tz = c[6] * xcg;
        return new Affine(c[0], c[1], c[2], tx, c[3], c[4], c[5], ty, c[6], c[7], c[8], tz);
    }

    /** Met à jour l'attitude, les actionneurs et les vecteurs pour la trame donnée. */
    public void show(TelemetryFrame f) {
        if (f == null || vehicle == null) return;
        rocketPose.setToTransform(fxPose(f.attitude(), f.cgX()));

        // Cardan : axe moteur aligné sur la direction de poussée, rotation autour du pivot
        double dp = Math.toRadians(f.tvcPitchDeg()), dy = Math.toRadians(f.tvcYawDeg());
        double ddx = Math.cos(dp) * Math.cos(dy), ddy = -Math.sin(dy), ddz = Math.sin(dp) * Math.cos(dy);
        Affine rot = new Affine();
        MeshFactory.alignX(rot, 0, 0, 0, ddx, ddy, ddz, 1);
        Affine m = new Affine();
        m.append(new Translate(-pivotX, 0, 0));
        m.append(rot);
        m.append(new Translate(pivotX, 0, 0));
        motorPose.setToTransform(m);

        // Gouvernes : rotation autour de leur axe d'envergure (y local)
        for (int i = 0; i < 4; i++) {
            if (finNodes[i] == null) continue;
            Affine a = new Affine();
            a.append(new Translate(-finCpX, 0, 0));
            a.append(new Rotate(f.finDeflectionDeg()[i], Rotate.Y_AXIS));
            a.append(new Translate(finCpX, 0, 0));
            finPose[i].setToTransform(a);
        }

        double len = vehicle.getRocket().getLength();
        // Poussée : la flèche se termine à la tuyère
        Vec3 tb = f.thrustBody();
        thrustArrow.setVisible(f.thrust() > 0.01);
        if (f.thrust() > 0.01) {
            double l = 0.25 * len * Math.min(1.5, Math.max(0.3, f.thrust() / 15));
            Vec3 d = tb.normalized();
            MeshFactory.alignX(thrustPose, -motorAftX - d.x * l, -d.y * l, -d.z * l, d.x, d.y, d.z, l, ARROW_W);
        }
        // Portance au CP
        Vec3 nb = f.aeroNormalBody();
        double nn = nb.norm();
        liftArrow.setVisible(nn > 1e-3);
        if (nn > 1e-3) {
            double l = 0.06 + 0.25 * len * Math.min(1, nn / 5);
            MeshFactory.alignX(liftPose, -f.cpX(), 0, 0, nb.x, nb.y, nb.z, l, ARROW_W);
        }
        // Vitesse air (direction de déplacement relatif), tracée depuis la pointe de l'ogive
        Vec3 vb = f.airVelocityBody();
        velArrow.setVisible(vb.norm() > 0.5);
        if (vb.norm() > 0.5) {
            double l = 0.1 + 0.4 * len * Math.min(1, vb.norm() / 100);
            MeshFactory.alignX(velPose, 0.01, 0, 0, vb.x, vb.y, vb.z, l, ARROW_W);
        }
        hud.setText(tr("ui.3d.hud",
                f.t(), f.phase(), f.altitude(), f.verticalSpeed(), f.mach(), f.tiltDeg(), f.alphaDeg(), f.rollDeg(),
                f.tvcPitchDeg(), f.tvcYawDeg(), f.tvcSaturated() ? " SAT" : "", f.thrust(), f.staticMarginCal(),
                f.kp(), f.kd()));
    }

    public boolean hasActiveFins() {
        return vehicle != null && vehicle.getMode() != ControlMode.NONE && vehicle.getMode().hasFins();
    }
}
