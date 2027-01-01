package io.github.jqssun.displaymirror;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.limelight.preferences.StreamPreset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    for (StreamPreset preset : _allPresets()) {
      assertTrue(preset.name, _hasItem(arrays, "resolution_values", preset.resolution));
      assertTrue(preset.name, _hasItem(arrays, "fps_values", String.valueOf(preset.fps)));
      assertTrue(preset.name, _hasItem(arrays, "video_frame_pacing_values", preset.framePacing));
    }
  }

  // a repeated name would leave the previous quality in place
  @Test
  public void everyQualityHasItsOwnName() {
    Set<String> names = new HashSet<>();
    for (StreamPreset preset : _allPresets()) {
      assertTrue(preset.name, names.add(preset.name));
    }
    assertEquals(10, names.size());
  }

  @Test
  public void gamesAlwaysPrefersTheLowestLatency() {
    for (GamesQuality quality : _allGamesQualities()) {
      StreamPreset preset = Profile.GAMES.streamPreset(quality);
      assertEquals("latency", preset.framePacing);
      assertEquals(quality.fullHd ? "1920x1080" : "1280x720", preset.resolution);
      assertEquals(quality.highFps ? 60 : 30, preset.fps);
      assertEquals(quality.highBitrate ? 20000 : 10000, preset.bitrateKbps);
    }
  }

  private static List<GamesQuality> _allGamesQualities() {
    List<GamesQuality> qualities = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      qualities.add(new GamesQuality((i & 1) != 0, (i & 2) != 0, (i & 4) != 0));
    }
    return qualities;
  }

  private static List<StreamPreset> _allPresets() {
    List<StreamPreset> presets = new ArrayList<>();
    presets.add(Profile.MOVIES.streamPreset(GamesQuality.DEFAULT));
    presets.add(Profile.SAVER.streamPreset(GamesQuality.DEFAULT));
    for (GamesQuality quality : _allGamesQualities()) {
      presets.add(Profile.GAMES.streamPreset(quality));
    }
    return presets;
  }

  private static boolean _hasItem(String xml, String array, String value) {
    int start = xml.indexOf("name=\"" + array + "\"");
    int end = xml.indexOf("</string-array>", start);
    return start >= 0 && xml.substring(start, end).contains("<item>" + value + "</item>");
  }
}
