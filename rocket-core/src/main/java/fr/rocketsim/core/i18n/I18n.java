package fr.rocketsim.core.i18n;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Internationalisation du moteur de calcul et de l'interface (Java pur, compatible Android).
 * <p>
 * Langues : anglais (référence / repli), français, espagnol, allemand, italien.
 * Les textes sont dans {@code fr/rocketsim/core/i18n/messages_xx.properties}
 * (ResourceBundle standard, caractères non ASCII échappés en \\uXXXX pour être
 * lus à l'identique par tous les JDK et par Android).
 * <p>
 * Par défaut la langue est celle du système si elle est prise en charge,
 * sinon l'anglais. Les motifs utilisent la syntaxe {@link String#format}.
 */
public final class I18n {
    private static final String BUNDLE = "fr.rocketsim.core.i18n.messages";

    /** Langues prises en charge (ordre d'affichage). */
    public static final List<Locale> SUPPORTED = Collections.unmodifiableList(List.of(
            Locale.ENGLISH, Locale.FRENCH, new Locale("es"), Locale.GERMAN, Locale.ITALIAN));

    /** Langue du système capturée au démarrage, avant toute modification de Locale.getDefault(). */
    private static final Locale SYSTEM = Locale.getDefault();

    private static volatile Locale locale;
    private static volatile ResourceBundle bundle;
    private static final List<Runnable> listeners = new ArrayList<>();

    static {
        setLocale(systemLocale());
    }

    private I18n() { }

    /** Langue du PC si elle est prise en charge, sinon anglais. */
    public static Locale systemLocale() {
        return supported(SYSTEM);
    }

    /** Ramène une locale quelconque à la langue prise en charge la plus proche. */
    public static Locale supported(Locale l) {
        if (l != null) for (Locale s : SUPPORTED) if (s.getLanguage().equals(l.getLanguage())) return s;
        return Locale.ENGLISH;
    }

    /** Change la langue courante (et la locale par défaut pour les formats numériques). */
    public static synchronized void setLocale(Locale l) {
        Locale s = supported(l);
        locale = s;
        bundle = ResourceBundle.getBundle(BUNDLE, s, I18n.class.getClassLoader(),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
        Locale.setDefault(s);
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    public static Locale getLocale() { return locale; }

    /** Code ISO de la langue courante ("en", "fr"...). */
    public static String code() { return locale.getLanguage(); }

    public static synchronized void addListener(Runnable r) { listeners.add(r); }

    /**
     * Texte traduit. Avec arguments, le motif est formaté par {@link String#format}
     * dans la locale courante. Une clé absente renvoie la clé elle-même.
     */
    public static String tr(String key, Object... args) {
        String p;
        try {
            p = bundle.getString(key);
        } catch (MissingResourceException e) {
            return key;
        }
        if (args == null || args.length == 0) return p;
        try {
            return String.format(locale, p, args);
        } catch (IllegalFormatException e) {
            return p;
        }
    }

    /** Variante avec valeur par défaut si la clé n'existe pas. */
    public static String trOr(String key, String def) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return def;
        }
    }

    /** true si la clé existe dans la langue courante. */
    public static boolean has(String key) {
        return bundle.containsKey(key);
    }

    /** Nom de la langue dans sa propre langue ("English", "Français"...). */
    public static String nativeName(Locale l) {
        String n = l.getDisplayLanguage(l);
        return n.isEmpty() ? l.getLanguage() : Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }
}
