package de.mondeo.obd;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Talks to an ELM327 adapter over any byte transport (USB serial or simulator). */
public class Elm327 {

    public interface Transport {
        void write(byte[] data) throws IOException;
        /** Returns number of bytes read, 0 on timeout. */
        int read(byte[] buf, int timeoutMs) throws IOException;
        void close();
    }

    public interface Logger {
        void log(String line);
    }

    private final Transport transport;
    private final Logger logger;
    private boolean can = true;
    private String protocol = "";
    private String version = "";
    /** Set to false while polling live data so the log is not flooded. */
    public volatile boolean logEnabled = true;

    public Elm327(Transport transport, Logger logger) {
        this.transport = transport;
        this.logger = logger;
    }

    public boolean isCan() { return can; }
    public String getProtocol() { return protocol; }
    public String getVersion() { return version; }

    private void drain() throws IOException {
        byte[] buf = new byte[256];
        for (int i = 0; i < 5; i++) {
            if (transport.read(buf, 20) <= 0) break;
        }
    }

    /** Sends one command and waits for the '>' prompt. */
    public synchronized String send(String cmd, int timeoutMs) throws IOException {
        drain();
        transport.write((cmd + "\r").getBytes(StandardCharsets.US_ASCII));
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[512];
        long end = System.currentTimeMillis() + timeoutMs;
        boolean prompt = false;
        while (!prompt && System.currentTimeMillis() < end) {
            int n = transport.read(buf, 100);
            for (int i = 0; i < n; i++) {
                char c = (char) (buf[i] & 0xFF);
                if (c == '>') { prompt = true; break; }
                if (c != 0) sb.append(c);
            }
        }
        String res = sb.toString().trim();
        // remove echo if echo is still on
        if (res.toUpperCase(Locale.US).startsWith(cmd.toUpperCase(Locale.US))) {
            res = res.substring(cmd.length()).trim();
        }
        if (logger != null && logEnabled) logger.log("> " + cmd + "   < " + res.replace("\r", " | ").replace("\n", ""));
        if (!prompt && res.isEmpty()) throw new IOException("Keine Antwort vom Adapter (" + cmd + ")");
        return res;
    }

    /** Checks if an ELM327 answers at the current baud rate. */
    public boolean probe() {
        try {
            String r = send("ATZ", 2500);
            if (r.toUpperCase(Locale.US).contains("ELM")) {
                version = r.replaceAll("[\\r\\n]+", " ").trim();
                return true;
            }
            r = send("ATI", 1000);
            if (r.toUpperCase(Locale.US).contains("ELM")) {
                version = r.trim();
                return true;
            }
        } catch (IOException ignored) { }
        return false;
    }

    /** Sets up the adapter and connects to the engine ECU. */
    public void init() throws IOException {
        send("ATE0", 1000);   // echo off
        send("ATL0", 1000);   // linefeeds off
        send("ATS0", 1000);   // spaces off
        send("ATH0", 1000);   // headers off
        send("ATAT1", 1000);  // adaptive timing
        // Mondeo Mk4 engine ECU: HS-CAN, ISO 15765-4, 11 bit, 500 kbaud = protocol 6
        send("ATSP6", 1000);
        String r = send("0100", 6000);
        if (ObdDecoder.isError(r) || ObdDecoder.parsePid(r, 0x00, 4) == null) {
            send("ATSP0", 1000); // automatic search as fallback
            r = send("0100", 12000);
            if (ObdDecoder.isError(r) || ObdDecoder.parsePid(r, 0x00, 4) == null) {
                throw new IOException("Motorsteuergerät antwortet nicht. Zündung an? Schalter auf HS?");
            }
        }
        String dpn = send("ATDPN", 1000).toUpperCase(Locale.US).replace("A", "").trim();
        int p = dpn.isEmpty() ? 6 : Character.digit(dpn.charAt(dpn.length() - 1), 16);
        can = p >= 6;
        protocol = send("ATDP", 1000).trim();
    }

    /** Asks the ECU which mode 01 PIDs it supports. */
    public Set<Integer> supportedPids() throws IOException {
        Set<Integer> all = new TreeSet<>();
        int base = 0x00;
        while (base <= 0xE0) {
            String r = send(String.format("01%02X", base), 3000);
            Set<Integer> s = ObdDecoder.parseSupported(r, base);
            if (s.isEmpty()) break;
            all.addAll(s);
            if (!s.contains(base + 0x20)) break;
            base += 0x20;
        }
        return all;
    }

    /** Reads one live value; returns NaN when not available. */
    public double readPid(Pid pid) throws IOException {
        String r = send(pid.command(), 1500);
        int[] d = ObdDecoder.parsePid(r, pid.id, pid.bytes);
        return d == null ? Double.NaN : pid.calc(d);
    }

    /** Liest einen unbekannten PID und gibt die Datenbytes als Hex-Text zurück (oder null). */
    public String readRaw(int pid) throws IOException {
        String r = send(String.format("01%02X", pid), 1500);
        String head = String.format("41%02X", pid);
        for (String m : ObdDecoder.messages(r)) {
            if (m.startsWith(head) && m.length() > head.length()) {
                StringBuilder sb = new StringBuilder();
                String data = m.substring(head.length());
                for (int i = 0; i + 1 < data.length(); i += 2) {
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(data, i, i + 2);
                }
                return sb.toString();
            }
        }
        return null;
    }

    public double readBatteryVoltage() throws IOException {
        return ObdDecoder.parseVoltage(send("ATRV", 1000));
    }

    /** Mode 01 PID 01: returns {engine light on (1/0), number of stored codes} or null. */
    public int[] readMilStatus() throws IOException {
        int[] d = ObdDecoder.parsePid(send("0101", 2000), 0x01, 4);
        if (d == null) return null;
        return new int[] {(d[0] & 0x80) != 0 ? 1 : 0, d[0] & 0x7F};
    }

    public List<String> readStoredCodes() throws IOException {
        return ObdDecoder.parseDtcs(send("03", 5000), "43", can);
    }

    public List<String> readPendingCodes() throws IOException {
        return ObdDecoder.parseDtcs(send("07", 5000), "47", can);
    }

    /** Mode 04: clears stored codes, freeze frame and readiness monitors. */
    public boolean clearCodes() throws IOException {
        String r = send("04", 8000);
        return ObdDecoder.lines(r).contains("44") || r.replace(" ", "").contains("44");
    }

    public void close() {
        try { send("ATPC", 500); } catch (IOException ignored) { }
        transport.close();
    }
}
