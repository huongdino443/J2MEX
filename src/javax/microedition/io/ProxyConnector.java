package javax.microedition.io;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.net.Authenticator;
import java.net.PasswordAuthentication;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.recompile.mobile.NetworkProxyConfig;

/** Outbound TCP proxy handshakes for MIDP socket and raw-TLS connections. */
public final class ProxyConnector {
    private static final int HANDSHAKE_TIMEOUT_MS = 10000;
    private static boolean runtimeAuthenticatorInstalled;

    private ProxyConnector() { }

    public static synchronized void resetRuntimeState() {
        if (runtimeAuthenticatorInstalled) Authenticator.setDefault(null);
        runtimeAuthenticatorInstalled = false;
    }

    static Socket openSocket(String targetHost, int targetPort, boolean timeouts)
            throws IOException {
        NetworkProxyConfig config = NetworkProxyConfig.get();
        Socket socket = new Socket();
        String connectHost = "direct".equals(config.type) ? targetHost : config.host;
        int connectPort = "direct".equals(config.type) ? targetPort : config.port;
        try {
            socket.connect(new InetSocketAddress(connectHost, connectPort),
                    timeouts ? 15000 : 0);
            if ("socks5".equals(config.type)) {
                socket.setSoTimeout(HANDSHAKE_TIMEOUT_MS);
                socks5Handshake(socket, targetHost, targetPort, config);
            } else if ("http".equals(config.type)) {
                socket.setSoTimeout(HANDSHAKE_TIMEOUT_MS);
                httpConnectHandshake(socket, targetHost, targetPort, config);
            }
            socket.setSoTimeout(0);
            return socket;
        } catch (IOException | RuntimeException error) {
            try { socket.close(); } catch (IOException closeError) {
                error.addSuppressed(closeError);
            }
            throw error;
        }
    }

    static Proxy urlConnectionProxy(NetworkProxyConfig config) {
        if ("socks5".equals(config.type) || "http".equals(config.type)) {
            installAuthenticator(config);
            return new Proxy("socks5".equals(config.type) ? Proxy.Type.SOCKS : Proxy.Type.HTTP,
                    new InetSocketAddress(config.host, config.port));
        }
        return Proxy.NO_PROXY;
    }

    private static synchronized void installAuthenticator(NetworkProxyConfig config) {
        if (config.username.isEmpty()) return;
        Authenticator.setDefault(new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() {
                if (getRequestorType() != RequestorType.PROXY
                        || !config.host.equalsIgnoreCase(getRequestingHost())
                        || config.port != getRequestingPort()) return null;
                return new PasswordAuthentication(config.username,
                        config.password.toCharArray());
            }
        });
        runtimeAuthenticatorInstalled = true;
    }

    private static void socks5Handshake(Socket socket, String targetHost, int targetPort,
            NetworkProxyConfig config) throws IOException {
        byte[] username = config.username.getBytes(StandardCharsets.UTF_8);
        byte[] password = config.password.getBytes(StandardCharsets.UTF_8);
        boolean authenticate = username.length > 0;
        if (username.length > 255 || password.length > 255)
            throw new IOException("SOCKS5 credentials exceed protocol limits");
        OutputStream output = socket.getOutputStream();
        InputStream input = socket.getInputStream();
        output.write(authenticate
                ? new byte[]{5, 2, 0, 2}
                : new byte[]{5, 1, 0});
        output.flush();
        byte[] method = readFully(input, 2);
        if ((method[0] & 0xff) != 5 || (method[1] & 0xff) == 0xff)
            throw new IOException("SOCKS5 proxy rejected available authentication methods");
        if ((method[1] & 0xff) == 2) {
            if (!authenticate) throw new IOException("SOCKS5 proxy requires authentication");
            output.write(1);
            output.write(username.length);
            output.write(username);
            output.write(password.length);
            output.write(password);
            output.flush();
            byte[] auth = readFully(input, 2);
            if ((auth[0] & 0xff) != 1 || (auth[1] & 0xff) != 0)
                throw new IOException("SOCKS5 proxy authentication failed");
        } else if ((method[1] & 0xff) != 0) {
            throw new IOException("SOCKS5 proxy selected an unsupported authentication method");
        }

        byte[] host = targetHost.getBytes(StandardCharsets.UTF_8);
        if (host.length == 0 || host.length > 255)
            throw new IOException("Target host is invalid for SOCKS5");
        output.write(new byte[]{5, 1, 0, 3, (byte) host.length});
        output.write(host);
        output.write((targetPort >>> 8) & 0xff);
        output.write(targetPort & 0xff);
        output.flush();

        byte[] response = readFully(input, 4);
        if ((response[0] & 0xff) != 5 || (response[1] & 0xff) != 0)
            throw new IOException("SOCKS5 CONNECT failed with reply "
                    + (response[1] & 0xff));
        int addressLength;
        switch (response[3] & 0xff) {
            case 1: addressLength = 4; break;
            case 4: addressLength = 16; break;
            case 3: addressLength = readFully(input, 1)[0] & 0xff; break;
            default: throw new IOException("SOCKS5 proxy returned an invalid address type");
        }
        readFully(input, addressLength + 2);
    }

    private static void httpConnectHandshake(Socket socket, String targetHost, int targetPort,
            NetworkProxyConfig config) throws IOException {
        String authority = targetHost + ":" + targetPort;
        StringBuilder request = new StringBuilder()
                .append("CONNECT ").append(authority).append(" HTTP/1.1\r\n")
                .append("Host: ").append(authority).append("\r\n");
        if (!config.username.isEmpty()) {
            String credentials = config.username + ":" + config.password;
            String encoded = Base64.getEncoder().encodeToString(
                    credentials.getBytes(StandardCharsets.UTF_8));
            request.append("Proxy-Authorization: Basic ").append(encoded).append("\r\n");
        }
        request.append("Proxy-Connection: keep-alive\r\n\r\n");
        OutputStream output = socket.getOutputStream();
        output.write(request.toString().getBytes(StandardCharsets.ISO_8859_1));
        output.flush();

        ByteArrayOutputStream headers = new ByteArrayOutputStream();
        InputStream input = socket.getInputStream();
        int matched = 0;
        while (headers.size() < 16384) {
            int value = input.read();
            if (value < 0) throw new IOException("HTTP proxy closed during CONNECT");
            headers.write(value);
            if ((matched == 0 || matched == 2) && value == '\r') matched++;
            else if ((matched == 1 || matched == 3) && value == '\n') matched++;
            else matched = value == '\r' ? 1 : 0;
            if (matched == 4) break;
        }
        if (matched != 4) throw new IOException("HTTP proxy response headers are too large");
        String response = new String(headers.toByteArray(), StandardCharsets.ISO_8859_1);
        int firstLineEnd = response.indexOf("\r\n");
        String status = firstLineEnd < 0 ? response : response.substring(0, firstLineEnd);
        String[] parts = status.split(" ", 3);
        if (parts.length < 2 || !parts[1].equals("200"))
            throw new IOException("HTTP CONNECT failed: " + status);
    }

    private static byte[] readFully(InputStream input, int length) throws IOException {
        byte[] result = new byte[length];
        int offset = 0;
        while (offset < length) {
            int count = input.read(result, offset, length - offset);
            if (count < 0) throw new IOException("Proxy closed during handshake");
            offset += count;
        }
        return result;
    }
}
