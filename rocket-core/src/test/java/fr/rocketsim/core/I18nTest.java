package fr.rocketsim.core;

import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.i18n.I18n;
import fr.rocketsim.core.sim.FlightEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class I18nTest {

    @AfterEach
    void restore() {
        I18n.setLocale(Locale.FRENCH);
    }

    @Test
    void allLanguagesHaveTheSameKeys() {
        ResourceBundle.Control noFallback = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);
        Set<String> ref = ResourceBundle.getBundle("fr.rocketsim.core.i18n.messages", Locale.ENGLISH, noFallback).keySet();
        assertTrue(ref.size() > 200);
        for (Locale l : I18n.SUPPORTED) {
            ResourceBundle b = ResourceBundle.getBundle("fr.rocketsim.core.i18n.messages", l, noFallback);
            assertEquals(ref, b.keySet(), "clés différentes pour " + l);
            if (!l.getLanguage().equals("en"))
                assertEquals(l.getLanguage(), b.getLocale().getLanguage(), "bundle propre absent pour " + l);
        }
    }

    @Test
    void translationsAndFormatsWork() {
        I18n.setLocale(Locale.GERMAN);
        assertEquals("Stabilitätsverlust", FlightEvent.Type.INSTABILITY.label());
        assertEquals("Gipfelhöhe          : 359,3 m bei t = 11,48 s", I18n.tr("summary.apogee", 359.3, 11.48));
        I18n.setLocale(Locale.ENGLISH);
        assertEquals("TVC (gimballed motor)", ControlMode.TVC.toString());
        assertEquals("Apogee              : 359.3 m at t = 11.48 s", I18n.tr("summary.apogee", 359.3, 11.48));
        I18n.setLocale(new Locale("es"));
        assertNotEquals(I18n.tr("ui.btn.tune"), "ui.btn.tune");
    }

    @Test
    void unsupportedLanguageFallsBackToEnglish() {
        assertEquals(Locale.ENGLISH, I18n.supported(Locale.JAPANESE));
        assertEquals("it", I18n.supported(Locale.ITALY).getLanguage());
        assertEquals("missing.key", I18n.tr("missing.key"));
    }
}
