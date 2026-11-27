package de.mondeo.obd;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Parses raw ELM327 text responses. No Android code, so it can be tested anywhere. */
public final class ObdDecoder {

    private ObdDecoder() {}

    /** Splits a response into non-empty lines without spaces, upper case. */
    public static List<String> lines(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        for (String l : raw.split("[\\r\\n]+")) {
            String s = l.replace(" ", "").replace(">", "").trim().toUpperCase(Locale.US);
            if (s.isEmpty() || s.startsWith("SEARCHING")) continue;
            out.add(s);
        }
        return out;
    }

    public static boolean isError(String raw) {
        if (raw == null) return true;
        String s = raw.replace(" ", "").toUpperCase(Locale.US);
        return s.contains("NODATA") || s.contains("UNABLETOCONNECT") || s.contains("ERROR")
                || s.contains("STOPPED") || s.trim().equals("?") || s.contains("BUSBUSY")
                || s.contains("FBERROR") || s.contains("CANERROR") || s.contains("BUFFERFULL")
                || s.trim().isEmpty();
    }

    public static boolean isHex(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            if (Character.digit(s.charAt(i), 16) < 0) return false;
        }
        return true;
    }

    public static int[] hexBytes(String hex) {
        int n = hex.length() / 2;
        int[] b = new int[n];
        for (int i = 0; i < n; i++) b[i] = Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        return b;
    }

    /**
     * Joins CAN multi-frame answers ("00A" / "0:..." / "1:...") into single messages.
     * Single-frame lines are returned as they are.
     */
    public static List<String> messages(String raw) {
        List<String> out = new ArrayList<>();
        StringBuilder multi = null;
        for (String l : lines(raw)) {
            int colon = l.indexOf(':');
            if (colon > 0 && colon <= 2 && isHex(l.substring(0, colon))) {
                if (multi == null) multi = new StringBuilder();
                multi.append(l.substring(colon + 1));
            } else if (l.length() == 3 && isHex(l)) {
                if (multi != null && multi.length() > 0) out.add(multi.toString());
                multi = new StringBuilder();
            } else if (isHex(l)) {
                if (multi != null && multi.length() > 0) { out.add(multi.toString()); multi = null; }
                out.add(l);
            }
        }
        if (multi != null && multi.length() > 0) out.add(multi.toString());
        return out;
    }

    /** Returns the data bytes for a mode 01 answer, or null if not found. */
    public static int[] parsePid(String raw, int pid, int bytes) {
        String head = String.format("41%02X", pid);
        for (String m : messages(raw)) {
            if (m.startsWith(head) && m.length() >= head.length() + 2 * bytes) {
                return hexBytes(m.substring(head.length(), head.length() + 2 * bytes));
            }
        }
        return null;
    }

    /** Parses the 4-byte bitmask of a "01 00/20/40..." request into PID numbers. */
    public static Set<Integer> parseSupported(String raw, int base) {
        Set<Integer> out = new LinkedHashSet<>();
        int[] d = parsePid(raw, base, 4);
        if (d == null) return out;
        for (int i = 0; i < 32; i++) {
            int byteIdx = i / 8, bit = 7 - (i % 8);
            if (((d[byteIdx] >> bit) & 1) == 1) out.add(base + i + 1);
        }
        return out;
    }

    /** Converts the 2 raw bytes into a code like P0401. */
    public static String dtcToString(int a, int b) {
        char[] sys = {'P', 'C', 'B', 'U'};
        return String.format("%c%d%X%02X", sys[(a >> 6) & 3], (a >> 4) & 3, a & 0xF, b);
    }

    /**
     * Parses mode 03 / 07 / 0A answers.
     * @param responseMode "43", "47" or "4A"
     * @param can true when the car talks CAN (byte count follows the mode byte)
     */
    public static List<String> parseDtcs(String raw, String responseMode, boolean can) {
        Set<String> codes = new LinkedHashSet<>();
        if (raw == null || raw.replace(" ", "").toUpperCase(Locale.US).contains("NODATA")) {
            return new ArrayList<>(codes);
        }
        for (String m : messages(raw)) {
            if (!m.startsWith(responseMode)) continue;
            String rest = m.substring(2);
            int[] d = hexBytes(rest);
            int start = 0, count = d.length / 2;
            if (can && d.length >= 1) {
                count = d[0];
                start = 1;
            }
            for (int i = 0; i < count; i++) {
                int idx = start + 2 * i;
                if (idx + 1 >= d.length) break;
                int a = d[idx], b = d[idx + 1];
                if (a == 0 && b == 0) continue;
                codes.add(dtcToString(a, b));
            }
        }
        return new ArrayList<>(codes);
    }

    /** "12.6V" -> 12.6 ; returns NaN on failure. */
    public static double parseVoltage(String raw) {
        for (String l : lines(raw)) {
            String s = l.replace("V", "");
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException ignored) { }
        }
        return Double.NaN;
    }
}
