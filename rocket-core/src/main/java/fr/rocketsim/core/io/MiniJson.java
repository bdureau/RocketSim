package fr.rocketsim.core.io;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lecteur / écrivain JSON minimal (RFC 8259) sans dépendance.
 * Objets -> {@link LinkedHashMap}, tableaux -> {@link ArrayList},
 * nombres -> {@link Double}, booléens, null, chaînes.
 */
public final class MiniJson {
    private final String s;
    private int i;

    private MiniJson(String s) { this.s = s; }

    public static Object parse(String json) {
        MiniJson p = new MiniJson(json);
        p.ws();
        Object v = p.value();
        p.ws();
        if (p.i != p.s.length()) throw new IllegalArgumentException("JSON: trailing characters at " + p.i);
        return v;
    }

    private void ws() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    private Object value() {
        if (i >= s.length()) throw new IllegalArgumentException("JSON: truncated");
        char c = s.charAt(i);
        switch (c) {
            case '{': return object();
            case '[': return array();
            case '"': return string();
            case 't': expect("true"); return Boolean.TRUE;
            case 'f': expect("false"); return Boolean.FALSE;
            case 'n': expect("null"); return null;
            default: return number();
        }
    }

    private void expect(String w) {
        if (!s.startsWith(w, i)) throw new IllegalArgumentException("JSON: '" + w + "' expected at " + i);
        i += w.length();
    }

    private Map<String, Object> object() {
        Map<String, Object> m = new LinkedHashMap<>();
        i++;
        ws();
        if (s.charAt(i) == '}') { i++; return m; }
        while (true) {
            ws();
            String k = string();
            ws();
            if (s.charAt(i++) != ':') throw new IllegalArgumentException("JSON : ':' attendu");
            ws();
            m.put(k, value());
            ws();
            char c = s.charAt(i++);
            if (c == '}') return m;
            if (c != ',') throw new IllegalArgumentException("JSON : ',' ou '}' attendu");
        }
    }

    private List<Object> array() {
        List<Object> l = new ArrayList<>();
        i++;
        ws();
        if (s.charAt(i) == ']') { i++; return l; }
        while (true) {
            ws();
            l.add(value());
            ws();
            char c = s.charAt(i++);
            if (c == ']') return l;
            if (c != ',') throw new IllegalArgumentException("JSON : ',' ou ']' attendu");
        }
    }

    private String string() {
        if (s.charAt(i) != '"') throw new IllegalArgumentException("JSON: string expected at " + i);
        i++;
        StringBuilder sb = new StringBuilder();
        while (true) {
            char c = s.charAt(i++);
            if (c == '"') return sb.toString();
            if (c == '\\') {
                char e = s.charAt(i++);
                switch (e) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'u': sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; break;
                    default: sb.append(e);
                }
            } else sb.append(c);
        }
    }

    private Double number() {
        int st = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        if (st == i) throw new IllegalArgumentException("JSON: unexpected value at " + i);
        return Double.parseDouble(s.substring(st, i));
    }

    // ------------------------------------------------------------------ écriture

    public static String write(Object o) {
        StringBuilder sb = new StringBuilder();
        write(sb, o, 0, false);
        return sb.toString();
    }

    public static String writePretty(Object o) {
        StringBuilder sb = new StringBuilder();
        write(sb, o, 0, true);
        return sb.toString();
    }

    private static void write(StringBuilder sb, Object o, int ind, boolean pretty) {
        if (o == null) sb.append("null");
        else if (o instanceof String str) quote(sb, str);
        else if (o instanceof Boolean) sb.append(o);
        else if (o instanceof Number n) {
            double d = n.doubleValue();
            if (!Double.isFinite(d)) sb.append("null");
            else if (d == Math.rint(d) && Math.abs(d) < 1e15) sb.append((long) d);
            else sb.append(Double.parseDouble(String.format(Locale.ROOT, "%.7g", d)));
        } else if (o instanceof double[] arr) {
            List<Object> l = new ArrayList<>();
            for (double v : arr) l.add(v);
            write(sb, l, ind, pretty);
        } else if (o instanceof Map<?, ?> m) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                if (pretty) newline(sb, ind + 1);
                quote(sb, String.valueOf(e.getKey()));
                sb.append(pretty ? ": " : ":");
                write(sb, e.getValue(), ind + 1, pretty);
            }
            if (pretty && !m.isEmpty()) newline(sb, ind);
            sb.append('}');
        } else if (o instanceof List<?> l) {
            boolean simple = l.stream().allMatch(x -> x instanceof Number);
            sb.append('[');
            for (int k = 0; k < l.size(); k++) {
                if (k > 0) sb.append(simple && pretty ? ", " : ",");
                if (pretty && !simple) newline(sb, ind + 1);
                write(sb, l.get(k), ind + 1, pretty);
            }
            if (pretty && !simple && !l.isEmpty()) newline(sb, ind);
            sb.append(']');
        } else quote(sb, o.toString());
    }

    private static void newline(StringBuilder sb, int ind) {
        sb.append('\n');
        sb.append("  ".repeat(ind));
    }

    private static void quote(StringBuilder sb, String s) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
    }
}
