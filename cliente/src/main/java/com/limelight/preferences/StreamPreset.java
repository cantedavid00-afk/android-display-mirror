package com.limelight.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import com.limelight.R;

/** Quality that the client asks the host for. */
public final class StreamPreset {
  private static final String FRAME_PACING_PREF_STRING = "frame_pacing";
  private static final String LAST_PRESET_PREF_STRING = "espejo_last_preset";

  public final String name;
  public final String resolution;
  public final int fps;
  public final int bitrateKbps;
  public final String framePacing;

  /**
   * @param resolution a value of resolution_values in Moonlight's arrays.xml
   * @param framePacing a value of video_frame_pacing_values in Moonlight's arrays.xml
   */
  public StreamPreset(
      String name, String resolution, int fps, int bitrateKbps, String framePacing) {
    this.name = name;
    this.resolution = resolution;
    this.fps = fps;
    this.bitrateKbps = bitrateKbps;
    this.framePacing = framePacing;
  }

  public Bundle toBundle() {
    Bundle bundle = new Bundle();
    bundle.putString("name", name);
    bundle.putString("resolution", resolution);
    bundle.putInt("fps", fps);
    bundle.putInt("bitrate", bitrateKbps);
    bundle.putString("pacing", framePacing);
    return bundle;
  }

  public static StreamPreset fromBundle(Bundle bundle) {
    return new StreamPreset(
        bundle.getString("name"),
        bundle.getString("resolution"),
        bundle.getInt("fps"),
        bundle.getInt("bitrate"),
        bundle.getString("pacing"));
  }

  /** what the client will ask for, including changes made by hand */
  public static String describeCurrent(Context context) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    return context.getString(
        R.string.requested_quality,
        prefs.getString(
            PreferenceConfiguration.RESOLUTION_PREF_STRING,
            PreferenceConfiguration.DEFAULT_RESOLUTION),
        prefs.getString(
            PreferenceConfiguration.FPS_PREF_STRING, PreferenceConfiguration.DEFAULT_FPS),
        prefs.getInt(
                PreferenceConfiguration.BITRATE_PREF_STRING,
                PreferenceConfiguration.getDefaultBitrate(context))
            / 1000);
  }

  /** only when another preset was chosen, so changes made by hand in Moonlight are kept */
  public void applyIfChanged(Context context) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    if (name.equals(prefs.getString(LAST_PRESET_PREF_STRING, null))) {
      return;
    }
    prefs
        .edit()
        .putString(LAST_PRESET_PREF_STRING, name)
        .putString(PreferenceConfiguration.RESOLUTION_PREF_STRING, resolution)
        .putString(PreferenceConfiguration.FPS_PREF_STRING, String.valueOf(fps))
        .putInt(PreferenceConfiguration.BITRATE_PREF_STRING, bitrateKbps)
        .putString(FRAME_PACING_PREF_STRING, framePacing)
        .apply();
  }
}
