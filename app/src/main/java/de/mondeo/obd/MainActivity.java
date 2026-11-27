package de.mondeo.obd;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hoho.android.usbserial.driver.UsbSerialDriver;
import com.hoho.android.usbserial.driver.UsbSerialProber;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends Activity {

    private static final String ACTION_USB_PERMISSION = "de.mondeo.obd.USB_PERMISSION";
    /** ELM327 USB cables usually run at 38400; some at 115200 or 9600. */
    private static final int[] BAUDS = {38400, 115200, 9600, 57600, 230400};
    private static final int KEY_BATTERY = -1;

    private static final int BG = 0xFF0E1116, CARD = 0xFF1A1F27, CARD2 = 0xFF252B35, ACCENT = 0xFF3DA9FC,
            TEXT = 0xFFF2F4F8, MUTED = 0xFF8A94A6, RED = 0xFFE5484D, AMBER = 0xFFFFB224, GREEN = 0xFF30A46C,
            COLD = 0xFF6CB6FF;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final AtomicInteger pollGen = new AtomicInteger();
    private volatile Elm327 elm;
    private volatile boolean connecting;
    private boolean isDemo;
    private boolean visible;
    private List<Pid> activePids = new ArrayList<>();
    private final Map<Integer, TextView> valueViews = new HashMap<>();
    private final ArrayDeque<String> logLines = new ArrayDeque<>();

    private UsbManager usbManager;
    private TextView statusText, logView;
    private View statusDot;
    private Button connectBtn, demoBtn;
    private Button[] tabs;
    private View[] pages;
    private int currentTab = 0;
    private LinearLayout tileContainer, codeList;

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        usbManager = (UsbManager) getSystemService(Context.USB_SERVICE);
        setContentView(buildUi());

        IntentFilter f = new IntentFilter();
        f.addAction(ACTION_USB_PERMISSION);
        f.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(usbReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(usbReceiver, f);
        }

        showNotConnected();
        selectTab(0);
        // Auto-connect when the adapter is already plugged in
        if (!UsbSerialProber.getDefaultProber().findAllDrivers(usbManager).isEmpty()) {
            connectUsb();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(intent.getAction()) && elm == null) {
            connectUsb();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        if (elm != null && currentTab == 0) startPolling();
    }

    @Override
    protected void onStop() {
        super.onStop();
        visible = false;
        stopPolling();
    }

    @Override
    protected void onDestroy() {
        try { unregisterReceiver(usbReceiver); } catch (Exception ignored) { }
        disconnect();
        io.shutdown();
        super.onDestroy();
    }

    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (ACTION_USB_PERMISSION.equals(action)) {
                if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                    connectUsb();
                } else {
                    setStatus("USB access was denied - tap CONNECT and allow it", RED);
                }
            } else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(action)) {
                if (elm != null && !isDemo) {
                    disconnect();
                    setStatus("USB adapter was unplugged", RED);
                }
            }
        }
    };

    // ------------------------------------------------------------------ connection

    private void connectUsb() {
        if (connecting || elm != null) return;
        List<UsbSerialDriver> drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager);
        if (drivers.isEmpty()) {
            setStatus("No USB OBD adapter found - is the cable plugged into the radio?", RED);
            log("No supported USB serial chip found. Connected USB devices:");
            for (UsbDevice d : usbManager.getDeviceList().values()) {
                log(String.format(Locale.US, "  VID %04X PID %04X  %s", d.getVendorId(), d.getProductId(), d.getDeviceName()));
            }
            return;
        }
        final UsbSerialDriver driver = drivers.get(0);
        final UsbDevice device = driver.getDevice();
        if (!usbManager.hasPermission(device)) {
            Intent i = new Intent(ACTION_USB_PERMISSION);
            i.setPackage(getPackageName());
            int flags = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
            usbManager.requestPermission(device, PendingIntent.getBroadcast(this, 0, i, flags));
            setStatus("Please allow USB access in the popup", AMBER);
            return;
        }
        connecting = true;
        setStatus("Opening USB adapter...", AMBER);
        log(String.format(Locale.US, "USB adapter: %s (VID %04X PID %04X)",
                driver.getClass().getSimpleName(), device.getVendorId(), device.getProductId()));
        io.submit(() -> {
            UsbTransport transport = null;
            try {
                UsbDeviceConnection conn = usbManager.openDevice(device);
                if (conn == null) throw new IOException("Cannot open USB device");
                transport = new UsbTransport(driver.getPorts().get(0), conn);
                Elm327 e = new Elm327(transport, this::logBg);
                boolean found = false;
                for (int baud : BAUDS) {
                    transport.setBaud(baud);
                    logBg("Trying " + baud + " baud...");
                    if (e.probe()) {
                        logBg("ELM327 answered at " + baud + " baud: " + e.getVersion());
                        found = true;
                        break;
                    }
                }
                if (!found) throw new IOException("Adapter does not answer (tried all baud rates)");
                finishConnect(e, false);
            } catch (Exception ex) {
                if (transport != null) transport.close();
                logBg("ERROR: " + ex.getMessage());
                runOnUiThread(() -> setStatus("Connection failed: " + ex.getMessage(), RED));
            } finally {
                connecting = false;
            }
        });
    }

    private void connectDemo() {
        if (connecting) return;
        disconnect();
        connecting = true;
        setStatus("Starting demo...", AMBER);
        io.submit(() -> {
            try {
                Elm327 e = new Elm327(new SimulatedElm(), this::logBg);
                e.probe();
                finishConnect(e, true);
            } catch (Exception ex) {
                logBg("ERROR: " + ex.getMessage());
            } finally {
                connecting = false;
            }
        });
    }

    /** Runs on the IO thread. */
    private void finishConnect(Elm327 e, boolean demo) throws IOException {
        runOnUiThread(() -> setStatus("Adapter found - connecting to engine ECU...", AMBER));
        e.init();
        Set<Integer> supported = e.supportedPids();
        logBg("Supported live values: " + supported);
        final List<Pid> pids = new ArrayList<>();
        for (Pid p : Pid.ALL) if (supported.contains(p.id)) pids.add(p);
        runOnUiThread(() -> {
            elm = e;
            isDemo = demo;
            activePids = pids;
            buildTiles();
            setStatus((demo ? "DEMO MODE - " : "Connected - ") + e.getProtocol(), demo ? AMBER : GREEN);
            connectBtn.setText("DISCONNECT");
            if (currentTab == 0 && visible) startPolling();
            if (currentTab == 1) readCodes();
        });
    }

    private void disconnect() {
        stopPolling();
        final Elm327 e = elm;
        elm = null;
        if (e != null) {
            try { io.submit(e::close); } catch (Exception ignored) { }
        }
        showNotConnected();
    }

    private void connectionLost(Exception ex) {
        runOnUiThread(() -> {
            if (elm == null) return;
            disconnect();
            setStatus("Connection lost: " + ex.getMessage(), RED);
        });
    }

    private void showNotConnected() {
        if (statusText == null) return;
        setStatus("Not connected - ignition ON, switch on HS, then tap CONNECT", MUTED);
        connectBtn.setText("CONNECT");
    }

    // ------------------------------------------------------------------ live data

    private void startPolling() {
        final Elm327 e = elm;
        if (e == null) return;
        final int gen = pollGen.incrementAndGet();
        final List<Pid> pids = new ArrayList<>(activePids);
        io.submit(() -> {
            e.logEnabled = false;
            try {
                while (gen == pollGen.get() && elm == e) {
                    double v = e.readBatteryVoltage();
                    postValue(KEY_BATTERY, v, null);
                    for (Pid p : pids) {
                        if (gen != pollGen.get()) break;
                        postValue(p.id, e.readPid(p), p);
                    }
                }
            } catch (IOException ex) {
                e.logEnabled = true;
                logBg("ERROR while reading live data: " + ex.getMessage());
                connectionLost(ex);
            } finally {
                e.logEnabled = true;
            }
        });
    }

    private void stopPolling() {
        pollGen.incrementAndGet();
    }

    private void postValue(final int key, final double v, final Pid p) {
        runOnUiThread(() -> {
            TextView t = valueViews.get(key);
            if (t == null) return;
            if (Double.isNaN(v)) {
                t.setText("--");
                return;
            }
            t.setText(p == null ? String.format(Locale.US, "%.1f", v) : p.format(v));
            int color = TEXT;
            if (key == 0x05) color = v < 70 ? COLD : (v > 105 ? RED : TEXT);
            if (key == KEY_BATTERY) color = v < 11.8 ? RED : (v > 15.0 ? AMBER : TEXT);
            t.setTextColor(color);
        });
    }

    private void buildTiles() {
        tileContainer.removeAllViews();
        valueViews.clear();
        List<Object[]> items = new ArrayList<>();
        items.add(new Object[] {KEY_BATTERY, "Battery (adapter)", "V"});
        for (Pid p : activePids) items.add(new Object[] {p.id, p.name, p.unit});

        int widthDp = getResources().getConfiguration().screenWidthDp;
        int cols = Math.max(2, Math.min(5, widthDp / 210));
        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                tileContainer.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            Object[] it = items.get(i);
            row.addView(makeTile((Integer) it[0], (String) it[1], (String) it[2]), tileParams());
        }
        int rest = items.size() % cols;
        if (rest != 0 && row != null) {
            for (int i = rest; i < cols; i++) {
                View spacer = new View(this);
                row.addView(spacer, tileParams());
            }
        }
    }

    private LinearLayout.LayoutParams tileParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(118), 1f);
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        return lp;
    }

    private View makeTile(int key, String label, String unit) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(14), dp(10), dp(14), dp(10));
        tile.setBackground(rounded(CARD, 14));

        tile.addView(text(label.toUpperCase(Locale.US), 13, MUTED, true));
        LinearLayout valueRow = new LinearLayout(this);
        valueRow.setOrientation(LinearLayout.HORIZONTAL);
        valueRow.setGravity(Gravity.BOTTOM);
        TextView value = text("--", 40, TEXT, true);
        valueRow.addView(value);
        TextView u = text(" " + unit, 16, MUTED, false);
        u.setPadding(0, 0, 0, dp(8));
        valueRow.addView(u);
        tile.addView(valueRow);
        valueViews.put(key, value);
        return tile;
    }

    // ------------------------------------------------------------------ fault codes

    private void readCodes() {
        final Elm327 e = elm;
        codeList.removeAllViews();
        if (e == null) {
            codeList.addView(info("Not connected. Tap CONNECT first (or DEMO to try the app)."));
            return;
        }
        stopPolling();
        codeList.addView(info("Reading fault codes from the engine ECU..."));
        io.submit(() -> {
            try {
                final int[] mil = e.readMilStatus();
                final List<String> stored = e.readStoredCodes();
                final List<String> pending = e.readPendingCodes();
                runOnUiThread(() -> showCodes(mil, stored, pending));
            } catch (IOException ex) {
                logBg("ERROR reading codes: " + ex.getMessage());
                connectionLost(ex);
            }
        });
    }

    private void showCodes(int[] mil, List<String> stored, List<String> pending) {
        codeList.removeAllViews();
        if (mil != null) {
            TextView m = text(mil[0] == 1 ? "Engine warning light: ON" : "Engine warning light: OFF",
                    18, mil[0] == 1 ? AMBER : GREEN, true);
            m.setPadding(dp(4), dp(4), dp(4), dp(10));
            codeList.addView(m);
        }
        if (stored.isEmpty() && pending.isEmpty()) {
            TextView ok = text("No fault codes stored in the engine ECU.", 20, GREEN, true);
            ok.setPadding(dp(4), dp(8), dp(4), dp(8));
            codeList.addView(ok);
        }
        for (String c : stored) codeList.addView(codeCard(c, "STORED", RED));
        for (String c : pending) codeList.addView(codeCard(c, "PENDING", AMBER));
        codeList.addView(info("Pending = fault seen once, not confirmed yet. "
                + "This app reads the engine ECU (OBD-II). ABS, airbag and body modules need FORScan."));
    }

    private View codeCard(String code, String type, int color) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.setBackground(rounded(CARD, 12));
        TextView c = text(code, 28, color, true);
        c.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        c.setMinWidth(dp(130));
        card.addView(c);
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.addView(text(DtcDescriptions.describe(code), 17, TEXT, false));
        right.addView(text(type, 12, color, true));
        card.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(5), 0, dp(5));
        card.setLayoutParams(lp);
        return card;
    }

    private void confirmClear() {
        if (elm == null) {
            readCodes();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Clear engine fault codes?")
                .setMessage("• Engine OFF, ignition ON.\n"
                        + "• Write the codes down first.\n"
                        + "• Clearing does not repair anything - if the fault is still there, the code comes back.\n"
                        + "• Readiness monitors are reset too, so do not clear right before the emissions test (AU).")
                .setPositiveButton("CLEAR", (d, w) -> clearCodes())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void clearCodes() {
        final Elm327 e = elm;
        if (e == null) return;
        stopPolling();
        codeList.removeAllViews();
        codeList.addView(info("Clearing fault codes..."));
        io.submit(() -> {
            try {
                boolean ok = e.clearCodes();
                logBg(ok ? "Fault codes cleared." : "ECU did not confirm clearing.");
                runOnUiThread(() -> {
                    setStatus(ok ? "Fault codes cleared" : "ECU did not confirm clearing (engine off, ignition on?)",
                            ok ? GREEN : AMBER);
                    readCodes();
                });
            } catch (IOException ex) {
                connectionLost(ex);
            }
        });
    }

    // ------------------------------------------------------------------ UI

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(12), dp(8), dp(12), dp(8));

        // top bar
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("MONDEO OBD", 22, ACCENT, true);
        title.setPadding(dp(4), 0, dp(18), 0);
        top.addView(title);
        statusDot = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(12), dp(12));
        dotLp.setMargins(0, 0, dp(8), 0);
        top.addView(statusDot, dotLp);
        statusText = text("", 15, MUTED, false);
        statusText.setMaxLines(2);
        top.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1f));
        demoBtn = button("DEMO", CARD2);
        demoBtn.setOnClickListener(v -> connectDemo());
        top.addView(demoBtn, btnParams());
        connectBtn = button("CONNECT", ACCENT);
        connectBtn.setOnClickListener(v -> {
            if (elm != null) disconnect(); else connectUsb();
        });
        top.addView(connectBtn, btnParams());
        root.addView(top, new LinearLayout.LayoutParams(-1, dp(60)));

        // tabs
        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"LIVE DATA", "FAULT CODES", "LOG"};
        tabs = new Button[names.length];
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            tabs[i] = button(names[i], CARD);
            tabs[i].setOnClickListener(v -> selectTab(idx));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
            lp.setMargins(dp(6), dp(6), dp(6), dp(6));
            tabBar.addView(tabs[i], lp);
        }
        root.addView(tabBar, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));

        // page 0: live data
        ScrollView liveScroll = new ScrollView(this);
        tileContainer = new LinearLayout(this);
        tileContainer.setOrientation(LinearLayout.VERTICAL);
        tileContainer.addView(info("Connect to see live data. Tap DEMO to test the app without a car."));
        liveScroll.addView(tileContainer);

        // page 1: fault codes
        LinearLayout faultPage = new LinearLayout(this);
        faultPage.setOrientation(LinearLayout.VERTICAL);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button read = button("READ FAULT CODES", ACCENT);
        read.setOnClickListener(v -> readCodes());
        Button clear = button("CLEAR FAULT CODES", RED);
        clear.setOnClickListener(v -> confirmClear());
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, dp(60), 1f);
        alp.setMargins(dp(6), dp(6), dp(6), dp(6));
        actions.addView(read, alp);
        LinearLayout.LayoutParams alp2 = new LinearLayout.LayoutParams(0, dp(60), 1f);
        alp2.setMargins(dp(6), dp(6), dp(6), dp(6));
        actions.addView(clear, alp2);
        faultPage.addView(actions);
        ScrollView codeScroll = new ScrollView(this);
        codeList = new LinearLayout(this);
        codeList.setOrientation(LinearLayout.VERTICAL);
        codeList.setPadding(dp(6), dp(4), dp(6), dp(4));
        codeScroll.addView(codeList);
        faultPage.addView(codeScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        // page 2: log
        ScrollView logScroll = new ScrollView(this);
        logView = text("", 12, MUTED, false);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextIsSelectable(true);
        logView.setPadding(dp(8), dp(8), dp(8), dp(8));
        logScroll.addView(logView);

        pages = new View[] {liveScroll, faultPage, logScroll};
        for (View p : pages) content.addView(p, new FrameLayout.LayoutParams(-1, -1));
        return root;
    }

    private void selectTab(int idx) {
        currentTab = idx;
        for (int i = 0; i < pages.length; i++) {
            pages[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            tabs[i].setBackground(rounded(i == idx ? ACCENT : CARD, 10));
            tabs[i].setTextColor(i == idx ? 0xFF000000 : TEXT);
        }
        if (idx == 0) startPolling(); else stopPolling();
        if (idx == 1 && elm != null && codeList.getChildCount() == 0) readCodes();
        if (idx == 2) refreshLog();
    }

    private void setStatus(String s, int color) {
        statusText.setText(s);
        statusText.setTextColor(color == MUTED ? MUTED : TEXT);
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        statusDot.setBackground(dot);
    }

    // ------------------------------------------------------------------ log

    private void logBg(String line) {
        runOnUiThread(() -> log(line));
    }

    private void log(String line) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        logLines.addLast(ts + "  " + line);
        while (logLines.size() > 400) logLines.removeFirst();
        if (currentTab == 2) refreshLog();
    }

    private void refreshLog() {
        StringBuilder sb = new StringBuilder();
        for (String l : logLines) sb.append(l).append('\n');
        logView.setText(sb.length() == 0 ? "No log entries yet." : sb.toString());
    }

    // ------------------------------------------------------------------ helpers

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView info(String s) {
        TextView t = text(s, 15, MUTED, false);
        t.setPadding(dp(8), dp(12), dp(8), dp(12));
        return t;
    }

    private Button button(String label, int color) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(color == ACCENT ? 0xFF000000 : TEXT);
        b.setBackground(rounded(color, 10));
        b.setPadding(dp(18), 0, dp(18), 0);
        return b;
    }

    private LinearLayout.LayoutParams btnParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(48));
        lp.setMargins(dp(6), 0, dp(6), 0);
        return lp;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }
}
