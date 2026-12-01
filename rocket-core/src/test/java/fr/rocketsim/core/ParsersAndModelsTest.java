package fr.rocketsim.core;

import fr.rocketsim.core.aero.AeroModel;
import fr.rocketsim.core.env.Atmosphere;
import fr.rocketsim.core.io.MiniJson;
import fr.rocketsim.core.io.RocketLoader;
import fr.rocketsim.core.motor.EngParser;
import fr.rocketsim.core.motor.Motor;
import fr.rocketsim.core.motor.MotorDatabase;
import fr.rocketsim.core.motor.RseParser;
import fr.rocketsim.core.rocket.FinSet;
import fr.rocketsim.core.rocket.Rocket;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParsersAndModelsTest {

    private static InputStream res(String name) {
        return ParsersAndModelsTest.class.getResourceAsStream("/" + name);
    }

    @Test
    void parseEng() throws Exception {
        String eng = """
                ; test
                T10 29 93 4-6-8 0.040 0.080 Test
                   0.1 10
                   1.0 10
                   2.0 10
                   2.1 0
                ;
                """;
        List<Motor> m = EngParser.parse(new ByteArrayInputStream(eng.getBytes(StandardCharsets.UTF_8)), "t.eng");
        assertEquals(1, m.size());
        Motor mo = m.get(0);
        assertEquals(0.029, mo.getDiameter(), 1e-9);
        assertEquals(2.1, mo.getBurnTime(), 1e-9);
        assertEquals(10, mo.thrust(1.5), 1e-9);
        assertEquals(0.040, mo.propellantRemaining(0), 1e-9);
        assertEquals(0.0, mo.propellantRemaining(2.1), 1e-9);
        assertTrue(mo.getPropellantMass() > mo.propellantRemaining(1.0));
        // Aller-retour RASP
        Motor again = EngParser.parse(new ByteArrayInputStream(EngParser.toEng(mo).getBytes(StandardCharsets.UTF_8)), "x").get(0);
        assertEquals(mo.getTotalImpulse(), again.getTotalImpulse(), 1e-3);
    }

    @Test
    void parseRse() throws Exception {
        String rse = """
                <engine-database><engine-list>
                <engine mfg="Test" code="G5" dia="29." len="124." initWt="110." propWt="60." delays="P">
                <data><eng-data t="0" f="0" m="60"/><eng-data t="0.2" f="12" m="59"/>
                <eng-data t="10" f="8" m="2"/><eng-data t="10.5" f="0" m="0"/></data></engine>
                </engine-list></engine-database>""";
        Motor m = RseParser.parse(new ByteArrayInputStream(rse.getBytes(StandardCharsets.UTF_8)), "t.rse").get(0);
        assertEquals("G5", m.getDesignation());
        assertEquals(0.060, m.getPropellantMass(), 1e-9);
        assertEquals(0.059, m.propellantRemaining(0.2), 1e-9);
    }

    @Test
    void embeddedDatabaseHasLongBurnMotors() {
        MotorDatabase db = new MotorDatabase();
        Motor f10 = db.find("F10").orElseThrow();
        assertEquals(77, f10.getTotalImpulse(), 0.5);
        assertTrue(f10.getBurnTime() > 5);
        assertTrue(db.getAll().size() >= 6);
    }

    @Test
    void parseOrkArchive() throws Exception {
        Rocket r = RocketLoader.load(res("exemple_tvc_sans_ailerons.ork"), "exemple_tvc_sans_ailerons.ork");
        assertEquals(0.60, r.getLength(), 1e-9);
        assertEquals(0.027, r.getReferenceRadius(), 1e-9);
        assertNotNull(r.getMotorMount());
        assertEquals("AeroTech F10", r.getMotorDesignationHint());
        assertTrue(r.getFinSets().isEmpty());
        assertEquals(0.5209, r.getDryMass(), 0.002);
    }

    @Test
    void parseRockSimAndBarrowmanFins() throws Exception {
        Rocket r = RocketLoader.load(res("exemple_ailerons_reduits.rkt"), "exemple_ailerons_reduits.rkt");
        FinSet f = r.getFinSets().get(0);
        assertEquals(3, f.getCount());
        assertEquals(0.05, f.getRootChord(), 1e-9);
        AeroModel aero = new AeroModel(r, null);
        // Barrowman classique : CNα(ailerons) ≈ 2,80 ; ogive = 2
        double cna = aero.coefficients(0, 0).cnAlpha();
        assertEquals(2.0 + 2.80, cna, 0.05);
        double cp = aero.coefficients(0, 0).xcpAlpha0();
        assertTrue(cp > 0.30 && cp < 0.36, "CP = " + cp);
    }

    @Test
    void isaAtmosphere() {
        Atmosphere a = new Atmosphere();
        assertEquals(1.225, a.at(0).density(), 1e-3);
        assertEquals(340.3, a.at(0).speedOfSound(), 0.2);
        assertEquals(0.3639, a.at(11000).density(), 2e-3);
    }

    @Test
    void jsonRoundTrip() {
        String s = MiniJson.write(Map.of("a", List.of(1.5, 2.0), "b", "é\"x"));
        Map<?, ?> m = (Map<?, ?>) MiniJson.parse(s);
        assertEquals("é\"x", m.get("b"));
        assertEquals(1.5, ((List<?>) m.get("a")).get(0));
    }
}
