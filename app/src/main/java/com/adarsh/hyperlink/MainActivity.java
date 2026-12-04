package com.adarsh.hyperlink;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
    EditText host, port, seconds;
    TextView status;
    Button start;
    final AtomicBoolean running = new AtomicBoolean(false);

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1); root.setPadding(28, 36, 28, 24);
        root.setBackgroundColor(0xfff5f7fb);
        TextView title = new TextView(this); title.setText("HyperLink"); title.setTextSize(30); title.setTypeface(null, Typeface.BOLD); title.setTextColor(0xff14213d);
        root.addView(title);
        TextView sub = new TextView(this); sub.setText("Wi-Fi UDP throughput test · Android → Windows"); sub.setTextSize(14); root.addView(sub);
        host = field("Windows IPv4 address"); root.addView(host);
        host.setText("192.168.1.10");
        port = field("UDP port"); port.setText("5201"); root.addView(port);
        seconds = field("Duration (seconds)"); seconds.setText("10"); root.addView(seconds);
        start = new Button(this); start.setText("START TEST"); root.addView(start);
        status = new TextView(this); status.setText("Run HyperLink.exe on Windows first."); status.setTextSize(17); status.setTextColor(0xff14213d); status.setPadding(0,24,0,0); root.addView(status);
        setContentView(root);
        start.setOnClickListener(v -> runTest());
    }
    EditText field(String hint) { EditText e = new EditText(this); e.setSingleLine(true); e.setHint(hint); return e; }

    void runTest() {
        final String address = host.getText().toString().trim();
        final int p, secs;
        try { p = Integer.parseInt(port.getText().toString()); secs = Math.max(1, Math.min(60, Integer.parseInt(seconds.getText().toString()))); }
        catch (Exception ex) { status.setText("Enter a valid port and duration."); return; }
        if (address.isEmpty() || p < 1 || p > 65535) { status.setText("Enter a valid Windows IP and port."); return; }
        start.setEnabled(false); status.setText("Testing…");
        new Thread(() -> {
            long sent = 0; String result;
            try (DatagramSocket socket = new DatagramSocket()) {
                socket.setSoTimeout(5000);
                InetAddress ip = InetAddress.getByName(address);
                byte[] data = new byte[1200];
                long end = System.nanoTime() + secs * 1_000_000_000L;
                long seq = 0;
                while (System.nanoTime() < end) {
                    ByteBuffer.wrap(data).putLong(seq++);
                    socket.send(new DatagramPacket(data, data.length, ip, p));
                    sent += data.length;
                }
                byte[] stop = ByteBuffer.allocate(16).putLong(-1L).putLong(sent).array();
                socket.send(new DatagramPacket(stop, stop.length, ip, p));
                byte[] reply = new byte[128];
                DatagramPacket response = new DatagramPacket(reply, reply.length);
                socket.receive(response);
                ByteBuffer bb = ByteBuffer.wrap(reply);
                long received = bb.getLong(), unique = bb.getLong();
                double mbps = received * 8.0 / secs / 1_000_000.0;
                double mbs = received / (double)secs / 1_000_000.0;
                result = String.format(java.util.Locale.US,
                    "Receiver measured\n%.2f MB/s  (%.1f Mbps)\nReceived: %.2f MB\nUnique packets: %d\nSent: %.2f MB",
                    mbs, mbps, received / 1e6, unique, sent / 1e6);
            } catch (Exception ex) { result = "Test failed: " + ex.getMessage() + "\nCheck IP, firewall and same Wi-Fi."; }
            final String text = result;
            runOnUiThread(() -> { status.setText(text); start.setEnabled(true); });
        }).start();
    }
}
