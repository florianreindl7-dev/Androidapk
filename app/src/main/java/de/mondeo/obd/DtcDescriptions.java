package de.mondeo.obd;

import java.util.HashMap;
import java.util.Map;

/** Kurzbeschreibungen häufiger Fehlercodes (Schwerpunkt Diesel). */
public final class DtcDescriptions {

    private static final Map<String, String> MAP = new HashMap<>();

    private static void a(String code, String text) { MAP.put(code, text); }

    static {
        a("P0016", "Kurbelwelle / Nockenwelle Position - Zuordnung fehlerhaft");
        a("P0045", "Ladedruckregelung A - Stromkreis / Unterbrechung");
        a("P0046", "Ladedruckregelung A - Bereich/Funktion");
        a("P0087", "Raildruck zu niedrig");
        a("P0088", "Raildruck zu hoch");
        a("P0089", "Kraftstoffdruckregler - Funktion");
        a("P0093", "Kraftstoffsystem - großes Leck erkannt");
        a("P0100", "Luftmassenmesser - Stromkreis");
        a("P0101", "Luftmassenmesser - Bereich/Funktion");
        a("P0102", "Luftmassenmesser - Signal zu niedrig");
        a("P0103", "Luftmassenmesser - Signal zu hoch");
        a("P0105", "Saugrohr-/Luftdrucksensor - Stromkreis");
        a("P0106", "Saugrohr-/Luftdrucksensor - Bereich/Funktion");
        a("P0107", "Saugrohr-/Luftdrucksensor - Signal zu niedrig");
        a("P0108", "Saugrohr-/Luftdrucksensor - Signal zu hoch");
        a("P0110", "Ansauglufttemperatursensor - Stromkreis");
        a("P0112", "Ansauglufttemperatursensor - Signal zu niedrig");
        a("P0113", "Ansauglufttemperatursensor - Signal zu hoch");
        a("P0115", "Kühlmitteltemperatursensor - Stromkreis");
        a("P0116", "Kühlmitteltemperatursensor - Bereich/Funktion");
        a("P0117", "Kühlmitteltemperatursensor - Signal zu niedrig");
        a("P0118", "Kühlmitteltemperatursensor - Signal zu hoch");
        a("P0128", "Kühlmittel unter Thermostat-Regeltemperatur (Thermostat?)");
        a("P0180", "Kraftstofftemperatursensor A - Stromkreis");
        a("P0181", "Kraftstofftemperatursensor A - Bereich/Funktion");
        a("P0182", "Kraftstofftemperatursensor A - Signal zu niedrig");
        a("P0183", "Kraftstofftemperatursensor A - Signal zu hoch");
        a("P0190", "Raildrucksensor - Stromkreis");
        a("P0191", "Raildrucksensor - Bereich/Funktion");
        a("P0192", "Raildrucksensor - Signal zu niedrig");
        a("P0193", "Raildrucksensor - Signal zu hoch");
        a("P0201", "Einspritzdüse Zylinder 1 - Stromkreis");
        a("P0202", "Einspritzdüse Zylinder 2 - Stromkreis");
        a("P0203", "Einspritzdüse Zylinder 3 - Stromkreis");
        a("P0204", "Einspritzdüse Zylinder 4 - Stromkreis");
        a("P0234", "Ladedruck zu hoch (Überladung)");
        a("P0235", "Ladedrucksensor A - Stromkreis");
        a("P0236", "Ladedrucksensor A - Bereich/Funktion");
        a("P0237", "Ladedrucksensor A - Signal zu niedrig");
        a("P0238", "Ladedrucksensor A - Signal zu hoch");
        a("P0299", "Ladedruck zu niedrig");
        a("P0335", "Kurbelwellensensor A - Stromkreis");
        a("P0336", "Kurbelwellensensor A - Bereich/Funktion");
        a("P0340", "Nockenwellensensor A - Stromkreis");
        a("P0341", "Nockenwellensensor A - Bereich/Funktion");
        a("P0380", "Glühkerzen / Heizung Stromkreis A");
        a("P0381", "Glühkontrollleuchte - Stromkreis");
        a("P0400", "Abgasrückführung (AGR) - Durchfluss");
        a("P0401", "AGR - Durchfluss zu gering");
        a("P0402", "AGR - Durchfluss zu hoch");
        a("P0403", "AGR - Ansteuerung Stromkreis");
        a("P0404", "AGR - Bereich/Funktion");
        a("P0405", "AGR-Sensor A - Signal zu niedrig");
        a("P0406", "AGR-Sensor A - Signal zu hoch");
        a("P0470", "Abgasdrucksensor - Stromkreis");
        a("P0471", "Abgasdrucksensor - Bereich/Funktion");
        a("P0472", "Abgasdrucksensor - Signal zu niedrig");
        a("P0473", "Abgasdrucksensor - Signal zu hoch");
        a("P0480", "Kühlerlüfter 1 - Ansteuerung");
        a("P0500", "Geschwindigkeitssensor A");
        a("P0504", "Bremslichtschalter A/B - Signale passen nicht zusammen");
        a("P0544", "Abgastemperatursensor Bank 1 Sensor 1 - Stromkreis");
        a("P0545", "Abgastemperatursensor Bank 1 Sensor 1 - Signal zu niedrig");
        a("P0546", "Abgastemperatursensor Bank 1 Sensor 1 - Signal zu hoch (Unterbrechung?)");
        a("P0560", "Bordnetzspannung");
        a("P0562", "Bordnetzspannung zu niedrig");
        a("P0563", "Bordnetzspannung zu hoch");
        a("P0571", "Bremslichtschalter A - Stromkreis");
        a("P0603", "Steuergerät - interner Speicherfehler (KAM)");
        a("P0605", "Steuergerät - interner ROM-Fehler");
        a("P0606", "Steuergerät - Prozessorfehler");
        a("P0627", "Kraftstoffpumpe A - Ansteuerung / Unterbrechung");
        a("P0670", "Glühzeitsteuergerät - Stromkreis");
        a("P0671", "Glühkerze Zylinder 1 - Stromkreis");
        a("P0672", "Glühkerze Zylinder 2 - Stromkreis");
        a("P0673", "Glühkerze Zylinder 3 - Stromkreis");
        a("P0674", "Glühkerze Zylinder 4 - Stromkreis");
        a("P0700", "Getriebesteuerung meldet Fehler");
        a("P1000", "Ford: Diagnose-Bereitschaftstests noch nicht abgeschlossen");
        a("P2002", "Partikelfilter (DPF) - Wirkungsgrad zu gering");
        a("P242F", "Partikelfilter - Durchflussbegrenzung durch Asche");
        a("P2452", "DPF-Differenzdrucksensor - Stromkreis");
        a("P2453", "DPF-Differenzdrucksensor - Bereich/Funktion");
        a("P2454", "DPF-Differenzdrucksensor - Signal zu niedrig");
        a("P2455", "DPF-Differenzdrucksensor - Signal zu hoch");
        a("P2458", "Partikelfilter - Regenerationsdauer");
        a("P2463", "Partikelfilter - Rußansammlung zu hoch");
        a("P246B", "Fahrzeugbedingungen für DPF-Regeneration nicht erfüllt");
        a("P2146", "Einspritzdüsen Gruppe A - Versorgungsspannung");
        a("P2262", "Ladedruck nicht erkannt (mechanisch)");
        a("P2263", "Turbolader - Ladedrucksystem Funktion");
        a("U0073", "CAN-Bus A ausgefallen");
        a("U0100", "Keine Kommunikation mit Motorsteuergerät");
        a("U0121", "Keine Kommunikation mit ABS-Steuergerät");
        a("U0140", "Keine Kommunikation mit Karosseriesteuergerät");
        a("U0155", "Keine Kommunikation mit Kombiinstrument");
        a("U0252", "Keine Kommunikation mit Beleuchtungsmodul hinten B");
        a("U0416", "Ungültige Daten vom ESP-/Fahrdynamikmodul");
    }

    private DtcDescriptions() {}

    public static String describe(String code) {
        String d = MAP.get(code);
        if (d != null) return d;
        if (code.length() > 1 && code.charAt(1) != '0') {
            return "Herstellerspezifischer Code - nachschlagen (z. B. \"Ford " + code + "\" suchen)";
        }
        return "Keine Beschreibung hinterlegt - Code nachschlagen";
    }
}
