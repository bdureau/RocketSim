package fr.rocketsim.core.motor;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.io.MiniJson;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client for the public thrustcurve.org REST API (v1).
 * <ul>
 *   <li>POST /api/v1/search.json: search by designation / manufacturer / diameter</li>
 *   <li>POST /api/v1/download.json: file download (RASP format)</li>
 * </ul>
 * Uses {@link HttpURLConnection} (available on desktop and Android).
 */
public final class ThrustCurveClient {
    private static final String BASE = "https://www.thrustcurve.org/api/v1/";
    private final int timeoutMs;

    public ThrustCurveClient() { this(15000); }

    public ThrustCurveClient(int timeoutMs) { this.timeoutMs = timeoutMs; }

    /** Minimal search result. */
    public record SearchHit(String motorId, String manufacturer, String designation, String commonName,
                            double diameterMm, double totalImpulse, double burnTime, double avgThrust) {
        @Override
        public String toString() {
            return String.format("%s %s (Ø%.0f, %.0f N.s, %.1f s)", manufacturer, designation, diameterMm,
                    totalImpulse, burnTime);
        }
    }

    /**
     * Motor search. {@code commonName} e.g. "F10", {@code diameterMm} &lt;= 0 to ignore it.
     * {@code minBurnTime} allows filtering "Long Burn" motors (e.g. 3 s).
     */
    public List<SearchHit> search(String commonName, String manufacturer, double diameterMm, double minBurnTime)
            throws IOException {
        Map<String, Object> req = new LinkedHashMap<>();
        if (commonName != null && !commonName.isBlank()) {
            String n = commonName.trim().toUpperCase(java.util.Locale.ROOT);
            // The API only accepts commonName values matching (1/8A|1/4A|1/2A|[A-O])[0-9]+ (e.g. F10);
            // a full designation (G8ST, H13ST-P...) goes through the "designation" field.
            if (n.matches("(1/8A|1/4A|1/2A|[A-O])[0-9]+")) req.put("commonName", n);
            else req.put("designation", commonName.trim());
        }
        if (manufacturer != null && !manufacturer.isBlank()) req.put("manufacturer", manufacturer);
        if (diameterMm > 0) req.put("diameter", diameterMm);
        req.put("availability", "available");
        req.put("maxResults", 50);
        Object resp = MiniJson.parse(post("search.json", MiniJson.write(req)));
        List<SearchHit> hits = new ArrayList<>();
        Object results = ((Map<?, ?>) resp).get("results");
        if (results instanceof List<?> list) {
            for (Object o : list) {
                Map<?, ?> m = (Map<?, ?>) o;
                double bt = num(m.get("burnTimeS"));
                if (bt < minBurnTime) continue;
                hits.add(new SearchHit(str(m.get("motorId")), str(m.get("manufacturer")),
                        str(m.get("designation")), str(m.get("commonName")), num(m.get("diameter")),
                        num(m.get("totImpulseNs")), bt, num(m.get("avgThrustN"))));
            }
        }
        return hits;
    }

    /** Downloads the RASP curve(s) of the motor identified by {@code motorId}. */
    public List<Motor> download(String motorId) throws IOException {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("motorIds", List.of(motorId));
        req.put("format", "RASP");
        req.put("data", "file");
        Object resp = MiniJson.parse(post("download.json", MiniJson.write(req)));
        Object results = ((Map<?, ?>) resp).get("results");
        if (!(results instanceof List<?> list) || list.isEmpty())
            throw new IOException(tr("err.noDownload", motorId));
        List<Motor> motors = new ArrayList<>();
        for (Object o : list) {
            Map<?, ?> m = (Map<?, ?>) o;
            String b64 = str(m.get("data"));
            if (b64.isEmpty()) continue;
            byte[] raw = Base64.getMimeDecoder().decode(b64);
            try (InputStream in = new ByteArrayInputStream(raw)) {
                motors.addAll(EngParser.parse(in, "thrustcurve.org/" + motorId));
            }
            break; // the first curve (the most relevant one) is enough
        }
        if (motors.isEmpty()) throw new IOException(tr("err.emptyRasp", motorId));
        return motors;
    }

    private String post(String endpoint, String json) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(BASE + endpoint).openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(timeoutMs);
        c.setReadTimeout(timeoutMs);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Accept", "application/json");
        try (OutputStream os = c.getOutputStream()) {
            os.write(json.getBytes(StandardCharsets.UTF_8));
        }
        int code = c.getResponseCode();
        InputStream is = code < 400 ? c.getInputStream() : c.getErrorStream();
        String body = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        if (code >= 400) throw new IOException("thrustcurve.org HTTP " + code + " : " + body);
        return body;
    }

    private static String str(Object o) { return o == null ? "" : o.toString(); }

    private static double num(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        try {
            return o == null ? 0 : Double.parseDouble(o.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
