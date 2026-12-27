package local.y2.discovery;

import android.app.Activity;
import android.bluetooth.*;
import android.content.*;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import static android.view.KeyEvent.*;

public final class Picker extends Activity {
    private final Results results = new Results();
    private final TextView[] lines = new TextView[7];
    private BluetoothAdapter adapter;
    private BluetoothDevice pending;
    private boolean confirming, scanning;
    private int index;
    private String status = "Ready";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScanTrigger.active = true;
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Color.rgb(13, 25, 38));
        for (int i = 0; i < lines.length; i++) {
            TextView line = lines[i] = new TextView(this);
            line.setSingleLine();
            line.setEllipsize(TextUtils.TruncateAt.END);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(14, 0, 14, 0);
            line.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, i == 2 ? 25 : 19);
            line.setTextColor(i == 0 || i == 6 ? 0xff82e5e0 : Color.WHITE);
            if (i == 2) line.setBackgroundColor(0xff225887);
            layout.addView(line, new LinearLayout.LayoutParams(-1, 0, 1));
        }
        setContentView(layout);
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothDevice.ACTION_NAME_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_CLASS_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        registerReceiver(receiver, filter);
        adapter = BluetoothAdapter.getDefaultAdapter();
        scanning = adapter != null && adapter.isDiscovering();
        render();
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if (BluetoothAdapter.ACTION_DISCOVERY_STARTED.equals(action)) {
                scanning = true;
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                scanning = false;
                if (pending == null && !confirming) status = "Search complete";
            } else if (device != null && BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action)) {
                if (device.equals(pending)) {
                    int bond = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1);
                    if (bond == BluetoothDevice.BOND_BONDED || bond == BluetoothDevice.BOND_NONE) {
                        pending = null;
                        status = bond == BluetoothDevice.BOND_BONDED
                                ? "Paired. Back to Y2 to connect" : "Pairing failed. Try again";
                        lines[0].removeCallbacks(timeout);
                    }
                }
            } else if (device != null) {
                String name = device.getName();
                if (BluetoothDevice.ACTION_NAME_CHANGED.equals(action) || name == null)
                    name = intent.getStringExtra(BluetoothDevice.EXTRA_NAME) != null
                            ? intent.getStringExtra(BluetoothDevice.EXTRA_NAME) : name;
                BluetoothClass cls = intent.getParcelableExtra(BluetoothDevice.EXTRA_CLASS);
                if (cls == null) cls = device.getBluetoothClass();
                results.update(device.getAddress(), name, cls == null ? -1 : cls.getMajorDeviceClass(),
                        BluetoothDevice.ACTION_FOUND.equals(action));
            }
            render();
        }
    };

    private final Runnable timeout = new Runnable() {
        @Override public void run() {
            pending = null;
            status = "Check paired devices on Y2";
            render();
        }
    };

    private void select() {
        if (pending != null || adapter == null) return;
        if (index == 0) {
            if (scanning || adapter.isDiscovering()) return;
            if (adapter.isEnabled() && adapter.startDiscovery()) {
                results.rows.clear();
                scanning = true;
                status = "Searching";
            } else status = "Check Bluetooth and retry";
            return;
        }
        BluetoothDevice device = adapter.getRemoteDevice(results.rows.get(index - 1).address);
        if (device.getBondState() != BluetoothDevice.BOND_NONE) {
            status = "Check paired devices on Y2";
            confirming = false;
        } else if (!confirming) {
            confirming = true;
        } else {
            confirming = false;
            if (adapter.isDiscovering()) adapter.cancelDiscovery();
            scanning = false;
            if (device.createBond()) {
                pending = device;
                status = "Pairing...";
                lines[0].postDelayed(timeout, 45000);
            } else status = "Could not start pairing";
        }
    }

    @Override public boolean onKeyDown(int key, KeyEvent event) {
        if (event.getRepeatCount() != 0) return super.onKeyDown(key, event);
        switch (key) {
            case KEYCODE_DPAD_DOWN: case KEYCODE_DPAD_RIGHT: case KEYCODE_MEDIA_NEXT:
                if (!confirming && pending == null) index = (index + 1) % (results.rows.size() + 1);
                break;
            case KEYCODE_DPAD_UP: case KEYCODE_DPAD_LEFT: case KEYCODE_MEDIA_PREVIOUS:
                if (!confirming && pending == null) index = (index + results.rows.size()) % (results.rows.size() + 1);
                break;
            case KEYCODE_ENTER: case KEYCODE_DPAD_CENTER:
                select();
                break;
            case KEYCODE_MENU: case KEYCODE_BACK:
                if (confirming) confirming = false;
                else finish();
                break;
            default: return super.onKeyDown(key, event);
        }
        render();
        return true;
    }

    private void render() {
        int n = results.rows.size();
        lines[0].setText("Y2 Discovery    /    " + n + " found");
        lines[1].setText(confirming ? "Pair with this device?" : scanning ? "Searching..." : status);
        if (index == 0) {
            lines[2].setText(scanning ? "Search in progress" : "Search again");
            lines[3].setText("Open the case with both buds inside.");
            lines[4].setText("Double-tap the front for a white flash.");
            lines[5].setText(n == 0 ? "Select to search once the light flashes." : "Turn the wheel to see all devices.");
        } else {
            Results.Peer peer = results.rows.get(index - 1);
            lines[2].setText(index + "/" + n + "   " + peer.label());
            lines[3].setText(peer.address);
            lines[4].setText("First seen: " + (peer.firstNameMissing ? "unnamed" : "named")
                    + (peer.firstClassMismatch ? ", no audio class" : ", audio class"));
            lines[5].setText(confirming ? "Check the address before pairing." : "Wheel to browse. Select to review.");
        }
        lines[6].setText(confirming ? "Select to pair     Back to cancel" : "Back to return to the Y2");
    }

    @Override protected void onDestroy() {
        lines[0].removeCallbacks(timeout);
        unregisterReceiver(receiver);
        ScanTrigger.active = false;
        super.onDestroy();
    }
}
