package local.y2.discovery;

import android.bluetooth.BluetoothAdapter;
import android.content.*;
import android.os.SystemClock;

public final class ScanTrigger extends BroadcastReceiver {
    static boolean active;

    @Override public void onReceive(Context context, Intent intent) {
        if (active || !BluetoothAdapter.ACTION_DISCOVERY_STARTED.equals(intent.getAction())) return;
        SharedPreferences prefs = context.getSharedPreferences("search", Context.MODE_PRIVATE);
        long now = SystemClock.elapsedRealtime();
        long last = prefs.getLong("start", -1);
        boolean open = last >= 0 && now - last >= 3000 && now - last <= 90000;
        prefs.edit().putLong("start", open ? -1 : now).apply();
        if (open) context.startActivity(new Intent(context, Picker.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
