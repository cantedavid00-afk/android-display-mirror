package io.github.jqssun.displaymirror;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Presets for the settings this device controls. Resolution, frame rate and bitrate are requested
 * by Moonlight, so the UI only suggests them.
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
