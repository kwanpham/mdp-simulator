package js.technology.sgbibft2commonlibrary.util;

import jakarta.servlet.http.HttpServletRequest;
import lombok.experimental.UtilityClass;

import java.net.InetAddress;

@UtilityClass
public class NetworkUtils {

    public static String getClientIp(HttpServletRequest request) {
        String[] headers = {
                "X-Forwarded-For",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_CLIENT_IP",
                "HTTP_X_FORWARDED_FOR"
        };
        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // If multiple IPs are present in the header, take the first one
                if (ip.contains(",")) {
                    return ip.split(",")[0].trim();
                }
                return SystemStringUtils.sanitizeInput(ip);
            }
        }
        // Fallback to remote address if no proxy header is found
        return request.getRemoteAddr();
    }

    public static String getIp() {
        try {
            String ip = InetAddress.getLocalHost().getHostAddress();

//        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
//        while (interfaces.hasMoreElements()) {
//            NetworkInterface ni = interfaces.nextElement();
//            if (!ni.isUp() || ni.isLoopback()) continue;
//            Enumeration<InetAddress> addresses = ni.getInetAddresses();
//            while (addresses.hasMoreElements()) {
//                InetAddress addr = addresses.nextElement();
//                if (addr instanceof Inet4Address) {
//                    return addr.getHostAddress();
//                }
//            }
//        }
            String dockerHostIp = null;

            String host = "host.docker.internal"; // Works on Docker Desktop
            InetAddress address = InetAddress.getByName(host);
            dockerHostIp = address.getHostAddress();
            return ip + " - " + (dockerHostIp != null ? dockerHostIp : "");
        } catch (Exception ignored) {
            return "unknown";
        }


    }

}
