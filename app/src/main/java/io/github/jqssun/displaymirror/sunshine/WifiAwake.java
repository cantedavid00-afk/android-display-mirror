package io.github.jqssun.displaymirror.sunshine;

import android.content.Context;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;

/**
 * Stops the phone from napping its Wi-Fi radio, which delays what the client sends. It uses more
 * battery. From Android 14 it only works while the app is on screen; before, also behind a game.
 */
final class WifiAwake {
  private static final String TAG = "WifiAwake";
  // the process holds them, stopping the server ends the process
  private static final List<WifiManager.WifiLock> locks = new ArrayList<>();

  private WifiAwake() {}

  static synchronized void set(Context context, boolean awake) {
    if (!awake) {
      for (WifiManager.WifiLock lock : locks) {
        lock.release();
      }
      locks.clear();
      return;
    }
    if (!locks.isEmpty()) return;
    WifiManager wifiManager =
        (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    if (wifiManager == null) return;
    _acquire(wifiManager, WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Espejo:high_perf");
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      _acquire(wifiManager, WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "Espejo:low_latency");
    }
  }

  private static void _acquire(WifiManager wifiManager, int mode, String name) {
    try {
      WifiManager.WifiLock lock = wifiManager.createWifiLock(mode, name);
      lock.setReferenceCounted(false);
      lock.acquire();
      locks.add(lock);
    } catch (RuntimeException e) {
      // some phones reject it, streaming works without it
      Log.w(TAG, "Wi-Fi lock not available: " + name, e);
    }
  }
}
