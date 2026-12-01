package fr.rocketsim.core.io;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * DOM utilities (javax.xml, available in the JDK and on Android):
 * no JAXB/Jackson dependency needed, secure parsing (XXE disabled).
 */
public final class XmlUtil {
    private XmlUtil() { }

    public static Document parse(InputStream in) throws IOException {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(false);
            try {
                f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                f.setFeature("http://xml.org/sax/features/external-general-entities", false);
                f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            } catch (Exception ignored) {
                // Some implementations (Android) do not support every option
            }
            f.setExpandEntityReferences(false);
            DocumentBuilder b = f.newDocumentBuilder();
            return b.parse(in);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("XML invalide : " + e.getMessage(), e);
        }
    }

    /** Direct children (elements) of an element. */
    public static List<Element> children(Element e) {
        List<Element> out = new ArrayList<>();
        if (e == null) return out;
        NodeList nl = e.getChildNodes();
        for (int i = 0; i < nl.getLength(); i++) {
            Node n = nl.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE) out.add((Element) n);
        }
        return out;
    }

    /** First direct child with this name (case-insensitive). */
    public static Element child(Element e, String name) {
        if (e == null) return null;
        for (Element c : children(e)) if (c.getTagName().equalsIgnoreCase(name)) return c;
        return null;
    }

    public static String text(Element e, String name, String def) {
        Element c = child(e, name);
        if (c == null) return def;
        String t = c.getTextContent();
        return t == null ? def : t.trim();
    }

    /**
     * Lenient number reading: accepts "0.025", "auto", "auto 0.025".
     * Returns {@code def} for a bare "auto".
     */
    public static double num(Element e, String name, double def) {
        String t = text(e, name, null);
        return parseNum(t, def);
    }

    public static double parseNum(String t, double def) {
        if (t == null || t.isBlank()) return def;
        t = t.trim();
        if (t.toLowerCase().startsWith("auto")) {
            String rest = t.substring(4).trim();
            if (rest.isEmpty()) return def;
            t = rest;
        }
        try {
            return Double.parseDouble(t.replace(',', '.'));
        } catch (NumberFormatException ex) {
            return def;
        }
    }

    public static boolean isAuto(Element e, String name) {
        String t = text(e, name, null);
        return t != null && t.trim().toLowerCase().startsWith("auto");
    }

    public static double attrDouble(Element e, String attr, double def) {
        String v = e.getAttribute(attr);
        return parseNum(v, def);
    }
}
