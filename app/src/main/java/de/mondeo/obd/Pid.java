package de.mondeo.obd;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Ein OBD-II-Messwert (Modus 01) mit deutscher Bezeichnung und Umrechnungsformel. */
public final class Pid {

    public interface Formula {
        double calc(int[] d);
    }

    public final int id;
    public final String name;
    public final String unit;
    /** Anzahl der Datenbytes, die für die Formel gebraucht werden. */
    public final int bytes;
    public final int decimals;
    /** Wichtige Werte werden bei jedem Durchlauf gelesen, die anderen seltener. */
    public final boolean fast;
    /** Unbekannter Wert: wird als Rohdaten (Hex) angezeigt. */
    public final boolean raw;
    private final Formula formula;

    public Pid(int id, String name, String unit, int bytes, int decimals, boolean fast, Formula formula) {
        this.id = id;
        this.name = name;
        this.unit = unit;
        this.bytes = bytes;
        this.decimals = decimals;
        this.fast = fast;
        this.raw = false;
        this.formula = formula;
    }

    private Pid(int id) {
        this.id = id;
        this.name = String.format("PID %02X (unbekannt)", id);
        this.unit = "hex";
        this.bytes = 0;
        this.decimals = 0;
        this.fast = false;
        this.raw = true;
        this.formula = null;
    }

    /** Erzeugt einen Rohdaten-Eintrag für einen PID, den die App nicht kennt. */
    public static Pid unknown(int id) {
        return new Pid(id);
    }

    public double calc(int[] d) {
        return formula.calc(d);
    }

    public String command() {
        return String.format("01%02X", id);
    }

    public String format(double v) {
        return String.format(Locale.GERMANY, "%." + decimals + "f", v);
    }

    /** Zuletzt gelesener Luftdruck (kPa), um aus dem Saugrohrdruck den Ladedruck zu berechnen. */
    public static volatile double baroKpa = 101.0;

    private static int u16(int a, int b) { return 256 * a + b; }
    private static double pct(int a) { return a * 100.0 / 255.0; }
    private static double trim(int a) { return (a - 128) * 100.0 / 128.0; }
    private static double lambda(int a, int b) { return 2.0 * u16(a, b) / 65536.0; }

    /** PIDs, die nur Status/Bitmasken liefern und nicht als Messwert angezeigt werden. */
    public static boolean isStatusPid(int id) {
        switch (id) {
            case 0x00: case 0x20: case 0x40: case 0x60: case 0x80: case 0xA0: case 0xC0: case 0xE0:
            case 0x01: case 0x02: case 0x03: case 0x12: case 0x13: case 0x1C: case 0x1D: case 0x1E:
            case 0x41: case 0x51: case 0x65: case 0x8B:
                return true;
            default:
                return false;
        }
    }

    /** Alle bekannten Standard-Messwerte (SAE J1979, Modus 01). */
    public static final Pid[] ALL = new Pid[] {
        // --- wichtigste Werte (werden bei jedem Durchlauf gelesen) ---
        new Pid(0x0C, "Drehzahl", "U/min", 2, 0, true, d -> u16(d[0], d[1]) / 4.0),
        new Pid(0x0D, "Geschwindigkeit", "km/h", 1, 0, true, d -> d[0]),
        new Pid(0x0B, "Ladedruck (über Umgebung)", "bar", 1, 2, true, d -> (d[0] - baroKpa) / 100.0),
        new Pid(0x04, "Motorlast", "%", 1, 0, true, d -> pct(d[0])),
        new Pid(0x10, "Luftmasse", "g/s", 2, 1, true, d -> u16(d[0], d[1]) / 100.0),
        new Pid(0x23, "Raildruck", "bar", 2, 0, true, d -> u16(d[0], d[1]) * 10.0 / 100.0),
        new Pid(0x49, "Fahrpedal", "%", 1, 0, true, d -> pct(d[0])),
        new Pid(0x05, "Kühlmitteltemperatur", "°C", 1, 0, false, d -> d[0] - 40),

        // --- Temperaturen ---
        new Pid(0x0F, "Ansauglufttemperatur", "°C", 1, 0, false, d -> d[0] - 40),
        new Pid(0x46, "Außentemperatur", "°C", 1, 0, false, d -> d[0] - 40),
        new Pid(0x5C, "Öltemperatur", "°C", 1, 0, false, d -> d[0] - 40),
        new Pid(0x3C, "Katalysatortemperatur B1 S1", "°C", 2, 0, false, d -> u16(d[0], d[1]) / 10.0 - 40),
        new Pid(0x3D, "Katalysatortemperatur B2 S1", "°C", 2, 0, false, d -> u16(d[0], d[1]) / 10.0 - 40),
        new Pid(0x3E, "Katalysatortemperatur B1 S2", "°C", 2, 0, false, d -> u16(d[0], d[1]) / 10.0 - 40),
        new Pid(0x3F, "Katalysatortemperatur B2 S2", "°C", 2, 0, false, d -> u16(d[0], d[1]) / 10.0 - 40),
        new Pid(0x67, "Kühlmitteltemperatur (Sensor A)", "°C", 2, 0, false, d -> d[1] - 40),
        new Pid(0x68, "Ansauglufttemperatur (Sensor A)", "°C", 2, 0, false, d -> d[1] - 40),
        new Pid(0x6B, "AGR-Temperatur", "°C", 2, 0, false, d -> d[1] - 40),
        new Pid(0x77, "Ladeluftkühler-Temperatur", "°C", 2, 0, false, d -> d[1] - 40),
        new Pid(0x78, "Abgastemperatur Bank 1 Sensor 1", "°C", 3, 0, false, d -> u16(d[1], d[2]) / 10.0 - 40),
        new Pid(0x79, "Abgastemperatur Bank 2 Sensor 1", "°C", 3, 0, false, d -> u16(d[1], d[2]) / 10.0 - 40),
        new Pid(0x7C, "Partikelfilter-Temperatur", "°C", 3, 0, false, d -> u16(d[1], d[2]) / 10.0 - 40),
        new Pid(0x84, "Saugrohr-Oberflächentemperatur", "°C", 1, 0, false, d -> d[0] - 40),

        // --- Drücke ---
        new Pid(0x33, "Luftdruck", "kPa", 1, 0, false, d -> { baroKpa = d[0]; return d[0]; }),
        new Pid(0x0A, "Kraftstoffdruck", "kPa", 1, 0, false, d -> 3 * d[0]),
        new Pid(0x22, "Raildruck (relativ)", "kPa", 2, 0, false, d -> u16(d[0], d[1]) * 0.079),
        new Pid(0x59, "Raildruck (absolut)", "bar", 2, 0, false, d -> u16(d[0], d[1]) * 10.0 / 100.0),
        new Pid(0x73, "Abgasdruck", "kPa", 3, 2, false, d -> u16(d[1], d[2]) * 0.01),
        new Pid(0x7A, "DPF-Differenzdruck Bank 1", "kPa", 3, 2, false, d -> ((short) u16(d[1], d[2])) * 0.01),
        new Pid(0x7B, "DPF-Differenzdruck Bank 2", "kPa", 3, 2, false, d -> ((short) u16(d[1], d[2])) * 0.01),
        new Pid(0x32, "Tankentlüftung Dampfdruck", "Pa", 2, 0, false, d -> ((short) u16(d[0], d[1])) / 4.0),
        new Pid(0x53, "Tankentlüftung Druck (abs.)", "kPa", 2, 1, false, d -> u16(d[0], d[1]) / 200.0),

        // --- Luft, Gemisch, Abgasrückführung ---
        new Pid(0x66, "Luftmasse (Sensor A)", "g/s", 3, 1, false, d -> u16(d[1], d[2]) / 32.0),
        new Pid(0x2C, "AGR Sollwert", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x2D, "AGR Abweichung", "%", 1, 0, false, d -> trim(d[0])),
        new Pid(0x11, "Drosselklappe", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x45, "Drosselklappe (relativ)", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x47, "Drosselklappe B", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x48, "Drosselklappe C", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x4C, "Drosselklappe Sollwert", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x4A, "Fahrpedal E", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x4B, "Fahrpedal F", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x5A, "Fahrpedal (relativ)", "%", 1, 0, false, d -> pct(d[0])),
        new Pid(0x43, "Absolute Last", "%", 2, 0, false, d -> u16(d[0], d[1]) * 100.0 / 255.0),
        new Pid(0x44, "Lambda Sollwert", "λ", 2, 3, false, d -> lambda(d[0], d[1])),
        new Pid(0x24, "Lambda Sonde 1", "λ", 2, 3, false, d -> lambda(d[0], d[1])),
        new Pid(0x25, "Lambda Sonde 2", "λ", 2, 3, false, d -> lambda(d[0], d[1])),
        new Pid(0x34, "Lambda Sonde 1 (Strom)", "λ", 2, 3, false, d -> lambda(d[0], d[1])),
        new Pid(0x35, "Lambda Sonde 2 (Strom)", "λ", 2, 3, false, d -> lambda(d[0], d[1])),
        new Pid(0x14, "Lambdasonde B1 S1 Spannung", "V", 1, 3, false, d -> d[0] / 200.0),
        new Pid(0x15, "Lambdasonde B1 S2 Spannung", "V", 1, 3, false, d -> d[0] / 200.0),
        new Pid(0x06, "Gemischanpassung kurz B1", "%", 1, 1, false, d -> trim(d[0])),
        new Pid(0x07, "Gemischanpassung lang B1", "%", 1, 1, false, d -> trim(d[0])),
        new Pid(0x08, "Gemischanpassung kurz B2", "%", 1, 1, false, d -> trim(d[0])),
        new Pid(0x09, "Gemischanpassung lang B2", "%", 1, 1, false, d -> trim(d[0])),
        new Pid(0x2E, "Tankentlüftung Spülung", "%", 1, 0, false, d -> pct(d[0])),

        // --- Einspritzung, Drehmoment ---
        new Pid(0x5D, "Einspritzzeitpunkt", "°", 2, 1, false, d -> u16(d[0], d[1]) / 128.0 - 210),
        new Pid(0x5E, "Kraftstoffverbrauch", "l/h", 2, 1, false, d -> u16(d[0], d[1]) / 20.0),
        new Pid(0x0E, "Zündzeitpunkt", "°", 1, 1, false, d -> d[0] / 2.0 - 64),
        new Pid(0x61, "Drehmoment Fahrerwunsch", "%", 1, 0, false, d -> d[0] - 125),
        new Pid(0x62, "Drehmoment Ist", "%", 1, 0, false, d -> d[0] - 125),
        new Pid(0x63, "Referenz-Drehmoment", "Nm", 2, 0, false, d -> u16(d[0], d[1])),
        new Pid(0x8E, "Reibmoment", "%", 1, 0, false, d -> d[0] - 125),
        new Pid(0x52, "Ethanolanteil", "%", 1, 0, false, d -> pct(d[0])),

        // --- Elektrik, Füllstand ---
        new Pid(0x42, "Steuergerät-Spannung", "V", 2, 2, false, d -> u16(d[0], d[1]) / 1000.0),
        new Pid(0x2F, "Tankfüllstand", "%", 1, 0, false, d -> pct(d[0])),

        // --- Zähler ---
        new Pid(0x1F, "Zeit seit Motorstart", "s", 2, 0, false, d -> u16(d[0], d[1])),
        new Pid(0x21, "Strecke mit Motorkontrollleuchte", "km", 2, 0, false, d -> u16(d[0], d[1])),
        new Pid(0x4D, "Zeit mit Motorkontrollleuchte", "min", 2, 0, false, d -> u16(d[0], d[1])),
        new Pid(0x31, "Strecke seit Fehlerlöschung", "km", 2, 0, false, d -> u16(d[0], d[1])),
        new Pid(0x4E, "Zeit seit Fehlerlöschung", "min", 2, 0, false, d -> u16(d[0], d[1])),
        new Pid(0x30, "Warmläufe seit Fehlerlöschung", "", 1, 0, false, d -> d[0]),
        new Pid(0x7F, "Motorlaufzeit gesamt", "h", 5, 1, false,
                d -> ((((long) d[1] << 24) | ((long) d[2] << 16) | ((long) d[3] << 8) | d[4]) / 3600.0)),
        new Pid(0xA6, "Kilometerstand", "km", 4, 0, false,
                d -> ((((long) d[0] << 24) | ((long) d[1] << 16) | ((long) d[2] << 8) | d[3]) / 10.0)),
    };

    private static final Map<Integer, Pid> BY_ID = new HashMap<>();
    static {
        for (Pid p : ALL) BY_ID.put(p.id, p);
    }

    /** Bekannter PID oder null. */
    public static Pid byId(int id) {
        return BY_ID.get(id);
    }
}
