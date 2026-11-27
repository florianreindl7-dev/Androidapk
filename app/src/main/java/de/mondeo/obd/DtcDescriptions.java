package de.mondeo.obd;

import java.util.HashMap;
import java.util.Map;

/** Short descriptions for common generic (SAE) fault codes, focused on diesel engines. */
public final class DtcDescriptions {

    private static final Map<String, String> MAP = new HashMap<>();

    private static void a(String code, String text) { MAP.put(code, text); }

    static {
        a("P0016", "Crankshaft / camshaft position correlation");
        a("P0045", "Turbo boost control A circuit / open");
        a("P0046", "Turbo boost control A circuit range/performance");
        a("P0087", "Fuel rail pressure too low");
        a("P0088", "Fuel rail pressure too high");
        a("P0089", "Fuel pressure regulator performance");
        a("P0093", "Fuel system leak detected - large leak");
        a("P0100", "Mass air flow (MAF) circuit");
        a("P0101", "Mass air flow (MAF) range/performance");
        a("P0102", "Mass air flow (MAF) circuit low");
        a("P0103", "Mass air flow (MAF) circuit high");
        a("P0105", "MAP / barometric pressure circuit");
        a("P0106", "MAP / barometric pressure range/performance");
        a("P0107", "MAP / barometric pressure circuit low");
        a("P0108", "MAP / barometric pressure circuit high");
        a("P0110", "Intake air temperature sensor circuit");
        a("P0112", "Intake air temperature sensor low");
        a("P0113", "Intake air temperature sensor high");
        a("P0115", "Coolant temperature sensor circuit");
        a("P0116", "Coolant temperature sensor range/performance");
        a("P0117", "Coolant temperature sensor low");
        a("P0118", "Coolant temperature sensor high");
        a("P0128", "Coolant below thermostat regulating temperature (thermostat?)");
        a("P0180", "Fuel temperature sensor A circuit");
        a("P0181", "Fuel temperature sensor A range/performance");
        a("P0182", "Fuel temperature sensor A low");
        a("P0183", "Fuel temperature sensor A high");
        a("P0190", "Fuel rail pressure sensor circuit");
        a("P0191", "Fuel rail pressure sensor range/performance");
        a("P0192", "Fuel rail pressure sensor low");
        a("P0193", "Fuel rail pressure sensor high");
        a("P0201", "Injector circuit - cylinder 1");
        a("P0202", "Injector circuit - cylinder 2");
        a("P0203", "Injector circuit - cylinder 3");
        a("P0204", "Injector circuit - cylinder 4");
        a("P0234", "Turbo overboost condition");
        a("P0235", "Turbo boost sensor A circuit");
        a("P0236", "Turbo boost sensor A range/performance");
        a("P0237", "Turbo boost sensor A low");
        a("P0238", "Turbo boost sensor A high");
        a("P0299", "Turbo underboost");
        a("P0335", "Crankshaft position sensor A circuit");
        a("P0336", "Crankshaft position sensor A range/performance");
        a("P0340", "Camshaft position sensor A circuit");
        a("P0341", "Camshaft position sensor A range/performance");
        a("P0380", "Glow plug / heater circuit A");
        a("P0381", "Glow plug indicator circuit");
        a("P0400", "EGR flow");
        a("P0401", "EGR flow insufficient");
        a("P0402", "EGR flow excessive");
        a("P0403", "EGR control circuit");
        a("P0404", "EGR circuit range/performance");
        a("P0405", "EGR sensor A circuit low");
        a("P0406", "EGR sensor A circuit high");
        a("P0470", "Exhaust pressure sensor circuit");
        a("P0471", "Exhaust pressure sensor range/performance");
        a("P0472", "Exhaust pressure sensor low");
        a("P0473", "Exhaust pressure sensor high");
        a("P0480", "Cooling fan 1 control circuit");
        a("P0500", "Vehicle speed sensor A");
        a("P0504", "Brake switch A/B correlation");
        a("P0544", "Exhaust gas temperature sensor circuit (bank 1 sensor 1)");
        a("P0545", "Exhaust gas temperature sensor low (bank 1 sensor 1)");
        a("P0546", "Exhaust gas temperature sensor high (bank 1 sensor 1)");
        a("P0560", "System voltage");
        a("P0562", "System voltage low");
        a("P0563", "System voltage high");
        a("P0571", "Brake switch A circuit");
        a("P0603", "ECU internal memory (KAM) error");
        a("P0605", "ECU internal ROM error");
        a("P0606", "ECU processor fault");
        a("P0627", "Fuel pump A control circuit / open");
        a("P0670", "Glow plug control module circuit");
        a("P0671", "Glow plug circuit - cylinder 1");
        a("P0672", "Glow plug circuit - cylinder 2");
        a("P0673", "Glow plug circuit - cylinder 3");
        a("P0674", "Glow plug circuit - cylinder 4");
        a("P0700", "Transmission control system (MIL request)");
        a("P1000", "Ford: OBD readiness tests not complete yet");
        a("P2002", "Diesel particulate filter (DPF) efficiency below threshold");
        a("P242F", "DPF restriction - ash accumulation");
        a("P2452", "DPF differential pressure sensor circuit");
        a("P2453", "DPF differential pressure sensor range/performance");
        a("P2454", "DPF differential pressure sensor low");
        a("P2455", "DPF differential pressure sensor high");
        a("P2458", "DPF regeneration duration");
        a("P2463", "DPF restriction - soot accumulation");
        a("P2146", "Injector group A supply voltage circuit");
        a("P2262", "Turbo boost pressure not detected (mechanical)");
        a("P2263", "Turbo boost system performance");
        a("U0073", "CAN bus A off");
        a("U0100", "Lost communication with engine ECU");
        a("U0121", "Lost communication with ABS module");
        a("U0140", "Lost communication with body control module");
        a("U0155", "Lost communication with instrument cluster");
    }

    private DtcDescriptions() {}

    public static String describe(String code) {
        String d = MAP.get(code);
        if (d != null) return d;
        if (code.length() > 1 && code.charAt(1) != '0') {
            return "Manufacturer-specific code - look it up (e.g. search \"Ford " + code + "\")";
        }
        return "No description stored - look up the code";
    }
}
