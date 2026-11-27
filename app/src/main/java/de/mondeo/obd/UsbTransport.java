package de.mondeo.obd;

import android.hardware.usb.UsbDeviceConnection;

import com.hoho.android.usbserial.driver.UsbSerialPort;

import java.io.IOException;

/** Byte transport over a USB serial chip (CH340, FTDI, PL2303, CP210x) in the ELM327 cable. */
public class UsbTransport implements Elm327.Transport {

    private final UsbSerialPort port;

    public UsbTransport(UsbSerialPort port, UsbDeviceConnection connection) throws IOException {
        this.port = port;
        port.open(connection);
        try { port.setDTR(true); } catch (Exception ignored) { }
        try { port.setRTS(true); } catch (Exception ignored) { }
    }

    public void setBaud(int baud) throws IOException {
        port.setParameters(baud, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE);
    }

    @Override
    public void write(byte[] data) throws IOException {
        port.write(data, 1000);
    }

    @Override
    public int read(byte[] buf, int timeoutMs) throws IOException {
        return port.read(buf, timeoutMs);
    }

    @Override
    public void close() {
        try { port.close(); } catch (IOException ignored) { }
    }
}
