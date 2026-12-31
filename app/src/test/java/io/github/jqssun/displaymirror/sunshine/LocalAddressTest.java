package io.github.jqssun.displaymirror.sunshine;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.InetAddress;
import org.junit.Test;

public class LocalAddressTest {
  private static boolean isReachable(String interfaceName, String address) throws Exception {
    return LocalAddress.isReachable(interfaceName, InetAddress.getByName(address));
  }

  @Test
  public void acceptsEveryPrivateRangeAHotspotCanUse() throws Exception {
    assertTrue(isReachable("wlan0", "192.168.43.1"));
    assertTrue(isReachable("swlan0", "10.20.30.1"));
    assertTrue(isReachable("ap0", "172.20.10.1"));
  }

  @Test
  public void ignoresMobileDataAndVpn() throws Exception {
    assertFalse(isReachable("rmnet_data0", "10.45.12.7"));
    assertFalse(isReachable("ccmni1", "10.45.12.7"));
    assertFalse(isReachable("v4-rmnet_data0", "192.168.1.5"));
    assertFalse(isReachable("tun0", "10.8.0.2"));
  }

  @Test
  public void ignoresPublicLinkLocalAndIpv6() throws Exception {
    assertFalse(isReachable("wlan0", "8.8.8.8"));
    assertFalse(isReachable("wlan0", "169.254.10.1"));
    assertFalse(isReachable("wlan0", "fe80::1"));
  }
}
