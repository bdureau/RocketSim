package fr.rocketsim.core;

import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.control.AutoTuner;
import fr.rocketsim.core.export.GainExporter;
import fr.rocketsim.core.io.RocketLoader;
import fr.rocketsim.core.rocket.DemoRockets;
import fr.rocketsim.core.sim.SimulationResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationTest {

    private RocketSimProject demo(ControlMode mode) {
        RocketSimProject p = new RocketSimProject();
        p.setRocket(DemoRockets.tvcNoFins());
        p.setMotor(p.getMotorDatabase().find("F10").orElseThrow());
        p.setMode(mode);
        p.getSimConfig().windSpeed = 2;
        p.getSimConfig().stopAtApogee = true;
        return p;
    }

    @Test
    void passiveUnstableRocketTumblesEarly() {
        SimulationResult r = demo(ControlMode.NONE).simulate(null);
        assertFalse(r.isStableFlight());
        assertTrue(r.instabilityTime < 3.0);
    }

    @Test
    void tvcStabilizesDuringBurnThenLosesControlAfterBurnout() {
        RocketSimProject p = demo(ControlMode.TVC);
        AutoTuner.Result tr = p.tune();
        assertTrue(tr.schedule().getPoints().size() > 50);
        SimulationResult r = p.simulate(null);
        assertTrue(r.maxTiltPoweredDeg < 5, "inclinaison propulsée " + r.maxTiltPoweredDeg);
        assertFalse(r.isStableFlight());
        assertTrue(r.instabilityTime > r.burnoutTime, "instabilité avant burnout");
        assertTrue(r.instabilityTime < r.burnoutTime + 3);
    }

    @Test
    void hybridModeStaysStableUntilApogee() {
        RocketSimProject p = demo(ControlMode.HYBRID);
        p.getFins().leadingEdgeX = 0.16;   // canards
        SimulationResult r = p.simulate(null);
        assertTrue(r.isStableFlight(), r.summary());
        assertTrue(r.apogee > 250);
    }

    @Test
    void sixDofApogeeMatchesNominalVerticalTrajectory() throws Exception {
        RocketSimProject p = new RocketSimProject();
        p.setRocket(RocketLoader.load(getClass().getResourceAsStream("/exemple_ailerons_reduits.rkt"), "x.rkt"));
        p.setMotor(p.getMotorDatabase().find("F10").orElseThrow());
        p.setMode(ControlMode.NONE);
        p.getSimConfig().tipOffRateDegS = 0;
        p.getSimConfig().stopAtApogee = true;
        AutoTuner.Result tr = p.tune();
        SimulationResult r = p.simulate(null);
        assertTrue(r.isStableFlight());
        assertEquals(tr.nominalApogee(), r.apogee, tr.nominalApogee() * 0.02);
    }

    @Test
    void exportsAreGenerated() {
        RocketSimProject p = demo(ControlMode.TVC);
        AutoTuner.Result tr = p.tune();
        String h = GainExporter.toHeader(tr.schedule(), p.getVehicle());
        assertTrue(h.contains("KP_PITCH[GAIN_TABLE_SIZE]"));
        assertTrue(h.contains("gains_lookup"));
        String j = GainExporter.toJson(tr.schedule(), p.getVehicle());
        assertTrue(j.contains("\"points\""));
    }
}
