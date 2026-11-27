# Mondeo OBD – own dashboard app for the Android head unit

For the Ford Mondeo Mk4 2.2 TDCi (2008) with an ELM327 USB cable ("Ford FORScan ELM327 USB V1.5", MS/HS switch).

**What it does**
- **Live data** in big tiles: RPM, speed, coolant, boost, engine load, air mass, intake air temp, fuel rail pressure, accelerator pedal, EGR, outside temp, battery voltage and more. Only the values the engine ECU supports are shown.
- **Fault codes**: shows the engine warning light status and stored and pending codes, with descriptions.
- **Clear fault codes**, with a safety confirmation.
- **Log** tab: shows the raw adapter communication for troubleshooting.
- **DEMO** button: simulates a car, so you can test the app on the radio without the cable.
- Connects automatically when the app opens with the cable plugged in. It can also open by itself when the cable is plugged in.

---

## 1. Build the APK (free, no programming tools needed)

GitHub builds the APK for you in the cloud.

1. Create a free account at **github.com** and sign in.
2. Click **+ (top right) → New repository**. Name it e.g. `MondeoOBD`, choose **Private**, and click **Create repository**.
3. On the new page, click **"uploading an existing file"**.
4. Unzip `MondeoOBD.zip` on your PC. Open the `MondeoOBD` folder, select **everything inside it** (`app`, `.github`, `build.gradle`, `settings.gradle`, `gradle.properties`, …) and drag it into the browser. Click **Commit changes**.
   - **Important:** the hidden folder `.github` must be uploaded too. On a Mac, press `Cmd + Shift + .` in Finder to show hidden folders.
   - If `.github` is missing after the upload: click **Add file → Create new file**, type the name `.github/workflows/build-apk.yml`, paste the contents of that file, and commit.
5. Open the **Actions** tab. The run "Build APK" starts on its own (if not: click *Build APK → Run workflow*). It takes about 3–5 minutes until it shows a green tick.
6. Click the finished run and scroll down to **Artifacts**. Download **MondeoOBD-apk** (a zip file) and unzip it. Inside is **`MondeoOBD.apk`**.

## 2. Install on the radio

1. Copy `MondeoOBD.apk` onto a USB stick and plug the stick into the radio.
2. On the radio, open the **file manager**, open the USB stick and tap the APK.
3. If Android asks: allow **"Install unknown apps"** for the file manager, then tap **Install**.
4. Remove the stick. "Mondeo OBD" now appears in the app list.
5. Test it first: open the app and tap **DEMO**. You should see moving values and two example fault codes.

## 3. Use it in the car

1. Set the cable switch to **HS** (the engine ECU is on HS-CAN).
2. Plug the cable into the OBD port (under the dashboard, driver's side), and the USB end into the radio.
3. Turn the ignition **ON** (engine running for live data).
4. Open the app. If Android asks for USB access, tick **"Use by default"** and tap **OK**.
5. The status turns green: "Connected – ISO 15765-4 (CAN 11/500)".

**Clearing fault codes:** engine OFF, ignition ON. Write the codes down first.
Clearing does not repair anything. It also resets the readiness monitors, so don't clear codes shortly before the emissions test (AU).

## Troubleshooting

| Problem | What to do |
|---|---|
| "No USB OBD adapter found" | Try another USB port on the radio (some are charge-only). The **LOG** tab lists all USB devices with VID/PID. |
| "Adapter does not answer" | Cable plugged into the car? Ignition on? Unplug and replug it, then tap CONNECT. |
| "Engine ECU does not answer" | Switch must be on **HS**. Ignition must be **ON**. |
| Values show "--" | The ECU doesn't deliver this value. That's normal for some values. |
| Car battery drains | The cable is powered by the OBD port all the time. Unplug it when the car is parked for several days. |

## Limits

This app reads the **engine ECU** with standard OBD-II (EOBD). ABS, airbag, instrument cluster and comfort modules (MS-CAN) use Ford-specific protocols. For those, use FORScan.

## For tinkerers / AI-assisted changes

- `Pid.java`: list of live values and their formulas. Add or remove tiles here.
- `DtcDescriptions.java`: fault code texts.
- `MainActivity.java`: user interface.
- `Elm327.java` / `ObdDecoder.java`: adapter communication and decoding.
- `SimulatedElm.java`: the demo car.

After a change, upload the file to GitHub again. A new APK is built automatically.
