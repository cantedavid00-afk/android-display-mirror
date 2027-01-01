package com.limelight;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import com.limelight.preferences.StreamPreset;

/**
 * Entry point for the host app. It runs in the client's process because Moonlight caches its
 * preferences there, so writing them from another process could lose changes.
 */
public class ClientLauncherActivity extends Activity {
  private static final String EXTRA_PRESET = "preset";

  /** preset null keeps the settings the user has in Moonlight */
  public static Intent createIntent(Context context, StreamPreset preset) {
    Intent intent = new Intent(context, ClientLauncherActivity.class);
    if (preset != null) {
      intent.putExtra(EXTRA_PRESET, preset.toBundle());
    }
    return intent;
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    Bundle preset = getIntent().getBundleExtra(EXTRA_PRESET);
    if (preset != null) {
      StreamPreset.fromBundle(preset).applyIfChanged(this);
    }
    Toast.makeText(
            getApplicationContext(), StreamPreset.describeCurrent(this), Toast.LENGTH_LONG)
        .show();
    startActivity(new Intent(this, PcView.class));
    finish();
  }
}
