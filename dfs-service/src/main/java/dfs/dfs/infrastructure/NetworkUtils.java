package dfs.dfs.infrastructure;

import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.*;
import java.util.Enumeration;

@Slf4j
public class NetworkUtils {

    public static String getBestIp() {
        try {
            String publicIp = fetchPublicIp();
            if (publicIp != null && !publicIp.isBlank())
                return publicIp;

            String localIp = getLocalNetworkIp();
            if (localIp != null)
                return localIp;

        } catch (Exception ignored) {
        }

        return "127.0.0.1";
    }

    private static String fetchPublicIp() {
        try {
            URL url = new URI("https://api.ipify.org").toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(1500);
            conn.setReadTimeout(1500);

            try (BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String ip = in.readLine();
                if (ip != null && ip.matches("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b")) {
                    return ip;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String getLocalNetworkIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (!iface.isUp() || iface.isLoopback()) continue;

                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
