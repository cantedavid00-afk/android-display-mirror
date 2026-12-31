package io.github.jqssun.displaymirror.sunshine;

import java.io.Closeable;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Keeps one announcement per local address. The address changes when the phone moves to another
 * Wi-Fi band or turns on the hotspot, and clients can't find it with the old one.
 */
final class Announcer {
  interface Publisher {
    Closeable publish(String address) throws IOException;
  }

  private final Publisher publisher;
  private final Map<String, Closeable> published = new HashMap<>();
  private boolean closed;

  Announcer(Publisher publisher) {
    this.publisher = publisher;
  }

  /** an address that fails is tried again on the next update */
  synchronized void update(Set<String> addresses) {
    if (closed) return;
    for (String address : new HashSet<>(published.keySet())) {
      if (!addresses.contains(address)) {
        _close(published.remove(address));
      }
    }
    for (String address : addresses) {
      if (published.containsKey(address)) continue;
      try {
        published.put(address, publisher.publish(address));
      } catch (IOException e) {
        // the network may still be coming up
      }
    }
  }

  synchronized void close() {
    closed = true;
    for (Closeable announcement : published.values()) {
      _close(announcement);
    }
    published.clear();
  }

  private static void _close(Closeable announcement) {
    try {
      announcement.close();
    } catch (IOException e) {
      // its network is already gone
    }
  }
}
