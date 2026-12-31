package io.github.jqssun.displaymirror.sunshine;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class AnnouncerTest {
  private final List<String> events = new ArrayList<>();
  private boolean networkDown;
  private final Announcer announcer =
      new Announcer(
          address -> {
            if (networkDown) throw new IOException("network is down");
            events.add("+" + address);
            return () -> events.add("-" + address);
          });

  private static Set<String> addresses(String... addresses) {
    return new HashSet<>(Arrays.asList(addresses));
  }

  @Test
  public void replacesTheAddressWhenThePhoneChangesNetwork() {
    announcer.update(addresses("192.168.1.10"));
    announcer.update(addresses("192.168.1.20"));
    assertEquals(Arrays.asList("+192.168.1.10", "-192.168.1.10", "+192.168.1.20"), events);
  }

  @Test
  public void keepsTheAnnouncementWhenNothingChanges() {
    announcer.update(addresses("192.168.1.10"));
    announcer.update(addresses("192.168.1.10"));
    assertEquals(Collections.singletonList("+192.168.1.10"), events);
  }

  @Test
  public void retriesAnAddressThatFailed() {
    networkDown = true;
    announcer.update(addresses("192.168.1.10"));
    networkDown = false;
    announcer.update(addresses("192.168.1.10"));
    assertEquals(Collections.singletonList("+192.168.1.10"), events);
  }

  @Test
  public void announcesNothingAfterClosing() {
    announcer.update(addresses("192.168.1.10"));
    announcer.close();
    announcer.update(addresses("192.168.1.20"));
    assertEquals(Arrays.asList("+192.168.1.10", "-192.168.1.10"), events);
  }
}
