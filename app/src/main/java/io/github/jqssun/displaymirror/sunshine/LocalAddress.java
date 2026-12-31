package io.github.jqssun.displaymirror.sunshine;

import java.net.Inet4Address;
import java.net.InetAddress;

final class LocalAddress {
  private LocalAddress() {}

  /**
   * Whether a client on the same Wi-Fi or hotspot can reach the address. A hotspot can use any
   * private range; mobile data and VPNs do too, but the client can't reach those.
   */
  static boolean isReachable(String interfaceName, InetAddress address) {
    return address instanceof Inet4Address
        && address.isSiteLocalAddress()
        && !interfaceName.matches("(rmnet|ccmni|pdp|v4-|tun|ppp|ipsec).*");
  }
}
