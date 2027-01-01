package io.github.jqssun.displaymirror.job;

/**
 * Drops frames from a source that is faster than the rate the client asked for. The native encoder
 * never goes below 60 FPS, so a 30 FPS request has to be honored before frames reach it.
 */
final class FrameLimiter {
  // capture times wobble around the exact rate
  private static final long TOLERANCE_NS = 4_000_000;

  private final long intervalNs;
  private boolean started;
  private long nextNs;

  /** @param fps 0 lets every frame through */
  FrameLimiter(int fps) {
    intervalNs = fps > 0 ? 1_000_000_000L / fps : 0;
  }

  /** true when the frame captured at this time should be sent */
  boolean accept(long timeNs) {
    if (intervalNs == 0) {
      return true;
    }
    long early = nextNs - timeNs;
    // a time further away than one interval means a pause, or another clock
    boolean continues = started && Math.abs(early) <= intervalNs;
    if (continues && early > TOLERANCE_NS) {
      return false;
    }
    nextNs = (continues ? nextNs : timeNs) + intervalNs;
    started = true;
    return true;
  }
}
