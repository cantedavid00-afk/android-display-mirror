package io.github.jqssun.displaymirror;

import com.limelight.preferences.StreamPreset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Presets for both roles. The device that shares its screen uses hostSettings(); resolution, frame
 * rate and bitrate are requested by the device that watches, with streamPreset().
 */
public enum Profile {
  MOVIES(true, "1920x1080", 20000, "balanced"),
  GAMES(false, "1280x720", 10000, "latency"),
  SAVER(false, "1280x720", 5000, "balanced");

  // same video path as upstream without Shizuku
  public static final Profile DEFAULT = GAMES;

  private static final int FPS = 60;

  private final boolean cropBlackBorders;
  private final String resolution;
  private final int bitrateKbps;
  private final String framePacing;

  Profile(boolean cropBlackBorders, String resolution, int bitrateKbps, String framePacing) {
    this.cropBlackBorders = cropBlackBorders;
    this.resolution = resolution;
    this.bitrateKbps = bitrateKbps;
    this.framePacing = framePacing;
  }

  public StreamPreset streamPreset() {
    return new StreamPreset(name(), resolution, FPS, bitrateKbps, framePacing);
  }

  public Map<String, Boolean> hostSettings() {
    Map<String, Boolean> settings = new LinkedHashMap<>();
    settings.put(Pref.KEY_MIRROR_ONLY, true);
    settings.put(Pref.KEY_SUNSHINE_H265, true);
    settings.put(Pref.KEY_CROP_BLACK_BORDERS, cropBlackBorders);
    settings.put(Pref.KEY_ROTATE_WITH_CONTENT, false);
    settings.put(Pref.KEY_SUNSHINE_INPUT_TO_EXTERNAL_DISPLAY, false);
    return settings;
  }

  /** the saved profile, or null when there is none or its settings were changed by hand */
  public static Profile resolve(String savedName, Predicate<String> isOn) {
    for (Profile profile : values()) {
      if (profile.name().equals(savedName)) {
        for (Map.Entry<String, Boolean> setting : profile.hostSettings().entrySet()) {
          if (isOn.test(setting.getKey()) != setting.getValue()) {
            return null;
          }
        }
        return profile;
      }
    }
    return null;
  }
}
