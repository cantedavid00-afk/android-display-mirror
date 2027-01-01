package io.github.jqssun.displaymirror.sunshine;

import android.content.Context;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.util.Log;
import io.github.jqssun.displaymirror.Pref;
import io.github.jqssun.displaymirror.Profile;
import io.github.jqssun.displaymirror.State;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import javax.jmdns.JmDNS;
import javax.jmdns.ServiceInfo;

public class SunshineHost {
  private static final String TAG = "SunshineHost";
  private static final long PORTS_TIMEOUT_MS = 5000;
  private static final long NETWORK_CHECK_MS = 5000;
  private static volatile boolean running;
  // another app holds a port of the server, so nobody could connect
  private static volatile boolean portsBusy;
  private static volatile boolean nativeStarted;

  public static boolean isRunning() {
    return running;
  }

  public static boolean arePortsBusy() {
    return portsBusy;
  }

  /** the native call crashes when the server never started */
  public static void stopServer() {
    if (nativeStarted) {
      SunshineServer.exitServer();
    }
  }

  public static void start(Context context) {
    if (running) {
      State.log("Sunshine server already running");
      return;
    }
    running = true;

    String name = Pref.getSunshineDeviceName();
    SunshineServer.setSunshineName(name);
    Context appContext = context.getApplicationContext();
    updateHevcMode();
    updateWifiAwake(appContext);

    new Thread(
            () -> {
              try {
                if (!ServerPorts.awaitFree(ServerPorts.ALL, PORTS_TIMEOUT_MS)) {
                  State.log("Sunshine server not started, another app is using its ports");
                  portsBusy = true;
                  State.refreshMainActivity();
                  return;
                }
                SunshineServer.setFileStatePath(
                    appContext.getFilesDir().getAbsolutePath() + "/sunshine_state.json");
                writeCertAndKey(appContext);
                Announcer announcer = new Announcer(SunshineHost::_publish);
                new Thread(
                        () -> {
                          try {
                            nativeStarted = true;
                            SunshineServer.start();
                          } catch (Throwable e) {
                            Log.e(TAG, "server thread quit", e);
                          } finally {
                            announcer.close();
                          }
                        })
                    .start();
                State.log("publishing Sunshine service name: " + name);
                _announce(appContext, announcer);
              } catch (Exception e) {
                Log.e(TAG, "Failed to initialize network service", e);
              }
            })
        .start();
  }

  /** follows the network for as long as the process lives, stopping the server ends it */
  private static void _announce(Context context, Announcer announcer) throws InterruptedException {
    Set<String> last = null;
    while (true) {
      Set<String> ips = getWifiIpAddresses(context);
      if (!ips.equals(last)) {
        State.log(
            ips.isEmpty()
                ? "unable to get WiFi IP address"
                : "publishing Sunshine IP: " + String.join(", ", ips));
        last = ips;
      }
      announcer.update(ips);
      Thread.sleep(NETWORK_CHECK_MS);
    }
  }

  private static Closeable _publish(String address) throws IOException {
    JmDNS jmdns = JmDNS.create(InetAddress.getByName(address));
    try {
      jmdns.registerService(
          ServiceInfo.create("_nvstream._tcp.local.", "Mirror", 47989, "Mirror"));
    } catch (IOException e) {
      jmdns.close();
      throw e;
    }
    Log.i(TAG, "JmDNS service registered, IP: " + address);
    return jmdns;
  }

  public static Set<String> getWifiIpAddresses(Context context) {
    Set<String> ips = new HashSet<>();
    WifiManager wifiManager =
        (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    if (wifiManager != null
        && wifiManager.isWifiEnabled()
        && wifiManager.getConnectionInfo() != null) {
      int ip = wifiManager.getConnectionInfo().getIpAddress();
      if (ip != 0) {
        byte[] bytes =
            new byte[] {
              (byte) (ip & 0xFF), (byte) (ip >> 8 & 0xFF), (byte) (ip >> 16 & 0xFF), (byte) (ip >> 24 & 0xFF)
            };
        try {
          ips.add(InetAddress.getByAddress(bytes).getHostAddress());
        } catch (UnknownHostException e) {
          Log.e(TAG, "Failed to get WiFi IP address", e);
        }
      }
    }
    try {
      Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
      while (nis.hasMoreElements()) {
        NetworkInterface ni = nis.nextElement();
        if (!ni.isUp() || ni.isLoopback()) continue;
        for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
          if (ia.getAddress() == null) continue;
          if (LocalAddress.isReachable(ni.getName(), ia.getAddress())) {
            ips.add(ia.getAddress().getHostAddress());
          }
        }
      }
    } catch (SocketException e) {
      Log.e(TAG, "Failed to get network interface IP addresses", e);
    }
    return ips;
  }

  /** Games trades battery for a faster answer */
  public static void updateWifiAwake(Context context) {
    WifiAwake.set(context, Pref.getProfile() == Profile.GAMES);
  }

  // applies immediately, clients pick the codec on their next connection
  public static void updateHevcMode() {
    if (!Pref.getSunshineH265()) {
      State.log("H.265 disabled in settings, clients will use H.264");
      SunshineServer.setHevcSupported(false);
      return;
    }
    SunshineServer.setHevcSupported(_hasH265Encoder());
  }

  private static boolean _hasH265Encoder() {
    try {
      MediaCodecList codecList = new MediaCodecList(MediaCodecList.REGULAR_CODECS);
      for (MediaCodecInfo codecInfo : codecList.getCodecInfos()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !codecInfo.isHardwareAccelerated()) {
          continue;
        }
        if (!codecInfo.isEncoder()) continue;
        for (String type : codecInfo.getSupportedTypes()) {
          if (type.equalsIgnoreCase("video/hevc")) {
            return true;
          }
        }
      }
      State.log("device does not support H.265/HEVC encoding");
    } catch (Exception e) {
      State.log("error checking H.265 encoding support: " + e.getMessage());
    }
    return false;
  }

  private static void writeCertAndKey(Context context) {
    File certFile = new File(context.getFilesDir(), "cacert.pem");
    File keyFile = new File(context.getFilesDir(), "cakey.pem");
    if (certFile.exists() && keyFile.exists()) {
      SunshineServer.setCertPath(certFile.getAbsolutePath());
      SunshineServer.setPkeyPath(keyFile.getAbsolutePath());
      return;
    }
    try {
      java.security.KeyPairGenerator kpg = java.security.KeyPairGenerator.getInstance("RSA");
      kpg.initialize(2048);
      java.security.KeyPair kp = kpg.generateKeyPair();
      javax.security.auth.x500.X500Principal dn =
          new javax.security.auth.x500.X500Principal("CN=Mirror");
      java.util.Date notBefore = new java.util.Date(System.currentTimeMillis() - 86400000L);
      java.util.Date notAfter =
          new java.util.Date(System.currentTimeMillis() + 20L * 365 * 86400000L);
      org.bouncycastle.cert.X509v3CertificateBuilder certBuilder =
          new org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder(
              dn,
              java.math.BigInteger.valueOf(System.currentTimeMillis()),
              notBefore,
              notAfter,
              dn,
              kp.getPublic());
      org.bouncycastle.operator.ContentSigner signer =
          new org.bouncycastle.operator.jcajce.JcaContentSignerBuilder("SHA256WithRSAEncryption")
              .build(kp.getPrivate());
      java.security.cert.X509Certificate cert =
          new org.bouncycastle.cert.jcajce.JcaX509CertificateConverter()
              .getCertificate(certBuilder.build(signer));
      String certPem =
          "-----BEGIN CERTIFICATE-----\n"
              + android.util.Base64.encodeToString(cert.getEncoded(), android.util.Base64.DEFAULT)
              + "-----END CERTIFICATE-----\n";
      // getEncoded() returns PKCS#8; OpenSSL accepts the PKCS#8 header too
      String keyPem =
          "-----BEGIN PRIVATE KEY-----\n"
              + android.util.Base64.encodeToString(
                  kp.getPrivate().getEncoded(), android.util.Base64.DEFAULT)
              + "-----END PRIVATE KEY-----\n";
      try (java.io.FileWriter w = new java.io.FileWriter(certFile)) {
        w.write(certPem);
      }
      try (java.io.FileWriter w = new java.io.FileWriter(keyFile)) {
        w.write(keyPem);
      }
      SunshineServer.setCertPath(certFile.getAbsolutePath());
      SunshineServer.setPkeyPath(keyFile.getAbsolutePath());
      Log.i(TAG, "Generated keypair: " + context.getFilesDir().getAbsolutePath());
    } catch (Exception e) {
      Log.e(TAG, "Failed to generate keypair", e);
    }
  }
}
