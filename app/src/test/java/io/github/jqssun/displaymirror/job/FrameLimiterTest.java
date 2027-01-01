package io.github.jqssun.displaymirror.job;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Test;

public class FrameLimiterTest {
  private static final long SECOND = 1_000_000_000L;

  /** frames that pass out of ten seconds of a screen at the given rate */
  private static int accepted(FrameLimiter limiter, int screenHz, long wobbleNs) {
    Random random = new Random(1);
    int count = 0;
    for (int i = 0; i < 10 * screenHz; i++) {
      long wobble = wobbleNs == 0 ? 0 : (long) ((random.nextDouble() * 2 - 1) * wobbleNs);
      if (limiter.accept(SECOND + i * SECOND / screenHz + wobble)) {
        count++;
      }
    }
    return count;
  }

  @Test
  public void halvesA60HzScreen() {
    assertEquals(300, accepted(new FrameLimiter(30), 60, 0), 1);
  }

  @Test
  public void keepsTheRateOnA120HzScreen() {
    assertEquals(300, accepted(new FrameLimiter(30), 120, 0), 1);
  }

  @Test
  public void keepsTheRateWhenCaptureTimesWobble() {
    assertEquals(300, accepted(new FrameLimiter(30), 60, 1_500_000), 3);
  }

  @Test
  public void keepsEveryFrameOfASlowerSource() {
    assertEquals(240, accepted(new FrameLimiter(30), 24, 0));
  }

  @Test
  public void letsEverythingThroughWithoutALimit() {
    assertEquals(1200, accepted(new FrameLimiter(0), 120, 1_500_000));
  }

  @Test
  public void sendsTheFirstFrameAfterAPauseOrAnotherClock() {
    FrameLimiter limiter = new FrameLimiter(30);
    assertTrue(limiter.accept(5 * SECOND));
    assertFalse(limiter.accept(5 * SECOND + 10_000_000));
    assertTrue(limiter.accept(60 * SECOND));
    assertTrue(limiter.accept(2 * SECOND));
    assertFalse(limiter.accept(2 * SECOND + 10_000_000));
  }
}
