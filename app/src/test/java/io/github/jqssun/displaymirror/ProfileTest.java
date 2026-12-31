package io.github.jqssun.displaymirror;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.limelight.preferences.StreamPreset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class ProfileTest {
  private static Profile resolve(String name, Map<String, Boolean> saved) {
    return Profile.resolve(name, key -> saved.getOrDefault(key, false));
  }

  @Test
  public void everyProfileIsRecognizedAfterApplyingIt() {
    for (Profile profile : Profile.values()) {
      assertEquals(profile, resolve(profile.name(), profile.hostSettings()));
    }
  }

  @Test
  public void changingAnySettingByHandMakesItCustom() {
    for (Profile profile : Profile.values()) {
      for (String key : profile.hostSettings().keySet()) {
        Map<String, Boolean> saved = new HashMap<>(profile.hostSettings());
        saved.put(key, !saved.get(key));
        assertNull(profile + " " + key, resolve(profile.name(), saved));
      }
    }
  }

  @Test
  public void unknownOrMissingNameIsCustom() {
    assertNull(resolve("", Profile.DEFAULT.hostSettings()));
    assertNull(resolve("OTHER", Profile.DEFAULT.hostSettings()));
  }

  @Test
  public void everyProfileMirrorsThePhone() {
    for (Profile profile : Profile.values()) {
      assertTrue(profile.hostSettings().get(Pref.KEY_MIRROR_ONLY));
      assertFalse(profile.hostSettings().get(Pref.KEY_SUNSHINE_INPUT_TO_EXTERNAL_DISPLAY));
    }
  }

  @Test
  public void onlyMoviesCropsBlackBorders() {
    for (Profile profile : Profile.values()) {
      assertEquals(
          profile == Profile.MOVIES, profile.hostSettings().get(Pref.KEY_CROP_BLACK_BORDERS));
    }
  }

  // Moonlight silently falls back to other values when it doesn't know one
  @Test
  public void streamPresetsUseValuesThatMoonlightOffers() throws Exception {
    String arrays =
        new String(
            Files.readAllBytes(
                Paths.get("../cliente/moonlight/app/src/main/res/values/arrays.xml")),
            StandardCharsets.UTF_8);
    for (Profile profile : Profile.values()) {
      StreamPreset preset = profile.streamPreset();
      assertTrue(preset.name, _hasItem(arrays, "resolution_values", preset.resolution));
      assertTrue(preset.name, _hasItem(arrays, "fps_values", String.valueOf(preset.fps)));
      assertTrue(preset.name, _hasItem(arrays, "video_frame_pacing_values", preset.framePacing));
    }
  }

  private static boolean _hasItem(String xml, String array, String value) {
    int start = xml.indexOf("name=\"" + array + "\"");
    int end = xml.indexOf("</string-array>", start);
    return start >= 0 && xml.substring(start, end).contains("<item>" + value + "</item>");
  }
}
