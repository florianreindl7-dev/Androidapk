package de.mondeo.obd;

/** One OBD-II mode 01 parameter (live value) with its decoding formula. */
public final class Pid {

    public interface Formula {
        double calc(int[] d);
    }

    public final int id;
    public final String name;
    public final String unit;
    public final int bytes;
    public final int decimals;
    private final Formula formula;

    public Pid(int id, String name, String unit, int bytes, int decimals, Formula formula) {
        this.id = id;
        this.name = name;
        this.unit = unit;
        this.bytes = bytes;
        this.decimals = decimals;
        this.formula = formula;
    }

    public double calc(int[] d) {
        return formula.calc(d);
    }

    public String command() {
        return String.format("01%02X", id);
    }

    public String format(double v) {
        return String.format(java.util.Locale.US, "%." + decimals + "f", v);
    }

    /** Last barometric pressure seen (kPa) - used to turn MAP into boost. */
    public static volatile double baroKpa = 101.0;

    /**
     * PIDs that make sense for a common-rail diesel (Mondeo 2.2 TDCi).
     * Only the ones the engine ECU reports as supported are shown.
     */
    public static final Pid[] ALL = new Pid[] {
        new Pid(0x0C, "Engine speed", "rpm", 2, 0, d -> (256 * d[0] + d[1]) / 4.0),
        new Pid(0x0D, "Vehicle speed", "km/h", 1, 0, d -> d[0]),
        new Pid(0x05, "Coolant temp", "°C", 1, 0, d -> d[0] - 40),
        new Pid(0x0B, "Boost pressure", "bar", 1, 2, d -> (d[0] - baroKpa) / 100.0),
        new Pid(0x04, "Engine load", "%", 1, 0, d -> d[0] * 100.0 / 255.0),
        new Pid(0x10, "Air mass flow", "g/s", 2, 1, d -> (256 * d[0] + d[1]) / 100.0),
        new Pid(0x0F, "Intake air temp", "°C", 1, 0, d -> d[0] - 40),
        new Pid(0x23, "Fuel rail pressure", "bar", 2, 0, d -> (256 * d[0] + d[1]) * 10.0 / 100.0),
        new Pid(0x49, "Accelerator pedal", "%", 1, 0, d -> d[0] * 100.0 / 255.0),
        new Pid(0x11, "Throttle position", "%", 1, 0, d -> d[0] * 100.0 / 255.0),
        new Pid(0x2C, "Commanded EGR", "%", 1, 0, d -> d[0] * 100.0 / 255.0),
        new Pid(0x46, "Outside air temp", "°C", 1, 0, d -> d[0] - 40),
        new Pid(0x5C, "Oil temp", "°C", 1, 0, d -> d[0] - 40),
        new Pid(0x2F, "Fuel level", "%", 1, 0, d -> d[0] * 100.0 / 255.0),
        new Pid(0x42, "ECU voltage", "V", 2, 1, d -> (256 * d[0] + d[1]) / 1000.0),
        new Pid(0x33, "Barometric pressure", "kPa", 1, 0, d -> { baroKpa = d[0]; return d[0]; }),
        new Pid(0x1F, "Time since start", "s", 2, 0, d -> 256 * d[0] + d[1]),
        new Pid(0x31, "Km since codes cleared", "km", 2, 0, d -> 256 * d[0] + d[1]),
    };
}
