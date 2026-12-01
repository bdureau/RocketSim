package fr.rocketsim.core.i18n;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Internationalisation of the computation engine and of the user interface (pure Java, Android compatible).
 * <p>
 * Languages: English (reference / fallback), French, Spanish, German, Italian.
 * The texts live in {@code fr/rocketsim/core/i18n/messages_xx.properties}
 * (standard ResourceBundle, non-ASCII characters escaped as \\uXXXX so that
 * every JDK and Android read them identically).
 * <p>
 * By default the language is the system language when supported,
 * otherwise English. Patterns use the {@link String#format} syntax.
 */
public final class I18n {
    private static final String BUNDLE = "fr.rocketsim.core.i18n.messages";

    /** Supported languages (display order). */
    public static final List<Locale> SUPPORTED = Collections.unmodifiableList(List.of(
            Locale.ENGLISH, Locale.FRENCH, new Locale("es"), Locale.GERMAN, Locale.ITALIAN));

    /** System language captured at start-up, before any change of Locale.getDefault(). */
    private static final Locale SYSTEM = Locale.getDefault();

    private static volatile Locale locale;
    private static volatile ResourceBundle bundle;
    private static final List<Runnable> listeners = new ArrayList<>();

    static {
        setLocale(systemLocale());
    }

    private I18n() { }

    /** Language of the computer if supported, otherwise English. */
    public static Locale systemLocale() {
        return supported(SYSTEM);
    }

    /** Maps any locale to the closest supported language. */
    public static Locale supported(Locale l) {
        if (l != null) for (Locale s : SUPPORTED) if (s.getLanguage().equals(l.getLanguage())) return s;
        return Locale.ENGLISH;
    }

    /** Changes the current language (and the default locale used for number formats). */
    public static synchronized void setLocale(Locale l) {
        Locale s = supported(l);
        locale = s;
        bundle = ResourceBundle.getBundle(BUNDLE, s, I18n.class.getClassLoader(),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
        Locale.setDefault(s);
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    public static Locale getLocale() { return locale; }

    /** ISO code of the current language ("en", "fr"...). */
    public static String code() { return locale.getLanguage(); }

    public static synchronized void addListener(Runnable r) { listeners.add(r); }

    /**
     * Translated text. With arguments, the pattern is formatted with {@link String#format}
     * in the current locale. A missing key returns the key itself.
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

    /** Variant with a default value when the key does not exist. */
    public static String trOr(String key, String def) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return def;
        }
    }

    /** true if the key exists in the current language. */
    public static boolean has(String key) {
        return bundle.containsKey(key);
    }

    /** Name of the language in that language ("English", "Français"...). */
    public static String nativeName(Locale l) {
        String n = l.getDisplayLanguage(l);
        return n.isEmpty() ? l.getLanguage() : Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }
}
