package io.github.jqssun.displaymirror;

import com.limelight.preferences.StreamPreset;

/** What the user can choose in the Games profile. Frame pacing is always the lowest latency. */
public final class GamesQuality {
  public static final GamesQuality DEFAULT = new GamesQuality(false, true, false);

  public final boolean fullHd;
  public final boolean highFps;
  public final boolean highBitrate;

  public GamesQuality(boolean fullHd, boolean highFps, boolean highBitrate) {
    this.fullHd = fullHd;
    this.highFps = highFps;
    this.highBitrate = highBitrate;
  }

  StreamPreset streamPreset() {
    String resolution = fullHd ? "1920x1080" : "1280x720";
    int fps = highFps ? 60 : 30;
    int bitrateKbps = highBitrate ? 20000 : 10000;
    // the client applies a preset only when its name changes
    String name = "GAMES " + resolution + " " + fps + " " + bitrateKbps;
    return new StreamPreset(name, resolution, fps, bitrateKbps, "latency");
  }
}
