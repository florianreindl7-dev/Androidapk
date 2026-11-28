package de.mondeo.obd;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Locale;

/** Fake ELM327 + diesel engine. Used for the "Demo" button and for testing without a car. */
public class SimulatedElm implements Elm327.Transport {

    private final ArrayDeque<Byte> out = new ArrayDeque<>();
    private final StringBuilder in = new StringBuilder();
    private final long start = System.currentTimeMillis();
    private boolean echo = true;
    private boolean codesPresent = true;

    // Demo-Auto: unterstützte PIDs (inkl. einem unbekannten 0x9D zum Testen der Rohdaten-Anzeige)
    private static final int[] SUPPORTED = {0x01, 0x04, 0x05, 0x0B, 0x0C, 0x0D, 0x0F, 0x10, 0x11, 0x1C, 0x1F, 0x20,
            0x23, 0x2C, 0x2F, 0x31, 0x33, 0x3C, 0x40, 0x42, 0x46, 0x49, 0x5C, 0x60, 0x7A, 0x80, 0x9D};

    @Override
    public synchronized void write(byte[] data) {
        for (byte b : data) {
            char c = (char) b;
            if (c == '\r') {
                String cmd = in.toString().trim().toUpperCase(Locale.US).replace(" ", "");
                in.setLength(0);
                String resp = answer(cmd);
                String full = (echo ? cmd + "\r" : "") + resp + "\r\r>";
                for (byte x : full.getBytes(StandardCharsets.US_ASCII)) out.add(x);
            } else {
                in.append(c);
            }
        }
    }

    @Override
    public synchronized int read(byte[] buf, int timeoutMs) {
        if (out.isEmpty()) {
            try { wait(Math.min(timeoutMs, 30)); } catch (InterruptedException ignored) { }
            return 0;
        }
        int n = 0;
        while (n < buf.length && !out.isEmpty()) buf[n++] = out.poll();
        return n;
    }

    @Override
    public void close() { }

    private String mask(int base) {
        long m = 0;
        for (int p : SUPPORTED) {
            if (p > base && p <= base + 32) m |= 1L << (32 - (p - base));
        }
        return m == 0 ? null : String.format("41%02X%08X", base, m);
    }

    private String answer(String cmd) {
        if (cmd.equals("ATZ")) { echo = true; return "\rELM327 v1.5"; }
        if (cmd.equals("ATE0")) { echo = false; return "OK"; }
        if (cmd.equals("ATI")) return "ELM327 v1.5";
        if (cmd.equals("ATRV")) return String.format(Locale.US, "%.1fV", 13.9 + wave(7) * 0.3);
        if (cmd.equals("ATDPN")) return "6";
        if (cmd.equals("ATDP")) return "ISO 15765-4 (CAN 11/500) - DEMO";
        if (cmd.startsWith("AT")) return "OK";
        if (cmd.equals("03")) return codesPresent ? "430204012002" : "4300";
        if (cmd.equals("07")) return codesPresent ? "47010380" : "4700";
        if (cmd.equals("04")) { codesPresent = false; return "44"; }
        if (cmd.length() == 4 && cmd.startsWith("01")) {
            int pid = Integer.parseInt(cmd.substring(2), 16);
            if (pid % 0x20 == 0) { String m = mask(pid); return m == null ? "NO DATA" : m; }
            String v = value(pid);
            return v == null ? "NO DATA" : String.format("41%02X", pid) + v;
        }
        return "?";
    }

    private double wave(double periodS) {
        double t = (System.currentTimeMillis() - start) / 1000.0;
        return (Math.sin(t * 2 * Math.PI / periodS) + 1) / 2; // 0..1
    }

    private static String b1(double v) { return String.format("%02X", Math.max(0, Math.min(255, (int) Math.round(v)))); }
    private static String b2(double v) { return String.format("%04X", Math.max(0, Math.min(65535, (int) Math.round(v)))); }

    private String value(int pid) {
        double w = wave(10);
        double rpm = 800 + 2600 * w;
        switch (pid) {
            case 0x01: return codesPresent ? "82076000" : "00076000";
            case 0x04: return b1(20 + 200 * w);
            case 0x05: return b1(88 + 40);
            case 0x0B: return b1(101 + 120 * w);
            case 0x0C: return b2(rpm * 4);
            case 0x0D: return b1(30 + 90 * wave(25));
            case 0x0F: return b1(28 + 40);
            case 0x10: return b2((8 + 120 * w) * 100);
            case 0x11: return b1(255 * (0.2 + 0.7 * w));
            case 0x1F: return b2((System.currentTimeMillis() - start) / 1000.0);
            case 0x23: return b2((250 + 1300 * w) * 10);
            case 0x2C: return b1(255 * 0.4 * (1 - w));
            case 0x2F: return b1(255 * 0.62);
            case 0x31: return b2(1234);
            case 0x33: return b1(99);
            case 0x42: return b2(13900);
            case 0x46: return b1(4 + 40);
            case 0x1C: return "06";
            case 0x3C: return b2((150 + 450 * w + 40) * 10);
            case 0x5C: return b1(85 + 40);
            case 0x7A: return "07" + b2((0.5 + 9 * w) * 100);
            case 0x9D: return "1234ABCD";
            case 0x49: return b1(255 * w);
            default: return null;
        }
    }
}
