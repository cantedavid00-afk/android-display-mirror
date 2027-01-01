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
  MOVIES(true),
  GAMES(false),
  SAVER(false);

  // same video path as upstream without Shizuku
  public static final Profile DEFAULT = GAMES;

  private final boolean cropBlackBorders;

  Profile(boolean cropBlackBorders) {
    this.cropBlackBorders = cropBlackBorders;
  }

  /** @param gamesQuality used only by GAMES */
  public StreamPreset streamPreset(GamesQuality gamesQuality) {
    switch (this) {
      case MOVIES:
        return new StreamPreset(name(), "1920x1080", 60, 20000, "balanced");
      case SAVER:
        return new StreamPreset(name(), "1280x720", 60, 5000, "balanced");
      default:
        return gamesQuality.streamPreset();
    }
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
