package io.github.jqssun.displaymirror.sunshine;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.InetSocketAddress;
import java.net.ServerSocket;
import org.junit.Test;

public class ServerPortsTest {
  private static ServerSocket occupy() throws Exception {
    ServerSocket socket = new ServerSocket();
    socket.bind(new InetSocketAddress("0.0.0.0", 0));
    return socket;
  }

  @Test
  public void reportsAPortInUse() throws Exception {
    try (ServerSocket other = occupy()) {
      assertFalse(ServerPorts.awaitFree(new int[] {other.getLocalPort()}, 0));
    }
  }

  @Test
  public void waitsUntilThePortIsReleased() throws Exception {
    ServerSocket other = occupy();
    int port = other.getLocalPort();
    Thread release =
        new Thread(
            () -> {
              try {
                Thread.sleep(200);
                other.close();
              } catch (Exception e) {
                throw new AssertionError(e);
              }
            });
    release.start();
    assertTrue(ServerPorts.awaitFree(new int[] {port}, 5000));
    release.join();
    // the check itself must not keep the port
    assertTrue(ServerPorts.awaitFree(new int[] {port}, 0));
  }
}
