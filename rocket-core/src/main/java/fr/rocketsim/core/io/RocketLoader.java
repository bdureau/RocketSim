package fr.rocketsim.core.io;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.rocket.Rocket;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** Point d'entrée unique d'import de fusée (.ork / .rkt). */
public final class RocketLoader {
    private RocketLoader() { }

    public static Rocket load(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            return load(in, f.getName());
        }
    }

    public static Rocket load(InputStream in, String name) throws IOException {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".rkt")) return RktParser.parse(in, name);
        if (n.endsWith(".ork") || n.endsWith(".xml")) return OrkParser.parse(in, name);
        throw new IOException(tr("err.format", name));
    }
}
