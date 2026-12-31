package io.github.jqssun.displaymirror.sunshine;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;

/**
 * Ports of the Sunshine server. They are inside the range Android hands out to outgoing
 * connections, so any app can be holding one. The native server doesn't report that failure.
 */
final class ServerPorts {
  // https, http and rtsp
  static final int[] ALL = {47984, 47989, 48010};
  private static final long RETRY_MS = 500;

  private ServerPorts() {}

  /** waits until every port can be used, false on timeout */
  static boolean awaitFree(int[] ports, long timeoutMs) throws InterruptedException {
    long deadline = System.nanoTime() + timeoutMs * 1_000_000;
    while (!_areFree(ports)) {
      if (System.nanoTime() >= deadline) {
        return false;
      }
      Thread.sleep(RETRY_MS);
    }
    return true;
  }

  private static boolean _areFree(int[] ports) {
    for (int port : ports) {
      try (ServerSocket socket = new ServerSocket()) {
        // same options as the native server
        socket.setReuseAddress(true);
        socket.bind(new InetSocketAddress("0.0.0.0", port));
      } catch (IOException e) {
        return false;
      }
    }
    return true;
  }
}
