package javax.microedition.io;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/** Exercises SOCKS5 and HTTP CONNECT tunnels without contacting public servers. */
public final class ProxyConnectorSmoke {
    private ProxyConnectorSmoke() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected socks5 or http");
        String type = args[0];
        try (ServerSocket proxy = new ServerSocket(0, 1,
                java.net.InetAddress.getByName("127.0.0.1"))) {
            File config = File.createTempFile("j2mex-proxy-smoke", ".properties");
            Properties values = new Properties();
            values.setProperty("type", type);
            values.setProperty("host", "127.0.0.1");
            values.setProperty("port", Integer.toString(proxy.getLocalPort()));
            values.setProperty("username", "smoke-user");
            values.setProperty("password", "smoke-pass");
            try (FileOutputStream output = new FileOutputStream(config)) {
                values.store(output, null);
            }
            System.setProperty("j2mex.network.proxy.config", config.getAbsolutePath());

            Throwable[] serverFailure = new Throwable[1];
            Thread server = new Thread(() -> {
                try (Socket peer = proxy.accept()) {
                    peer.setSoTimeout(3000);
                    if ("socks5".equals(type)) checkSocks(peer);
                    else checkHttp(peer);
                    int value = peer.getInputStream().read();
                    require(value == 7, "proxy tunnel did not carry client bytes");
                    peer.getOutputStream().write(42);
                    peer.getOutputStream().flush();
                } catch (Throwable error) {
                    serverFailure[0] = error;
                }
            }, "ProxyConnectorSmokeServer");
            server.start();

            try (Socket tunnel = ProxyConnector.openSocket("example.invalid", 443, true)) {
                tunnel.getOutputStream().write(7);
                tunnel.getOutputStream().flush();
                require(tunnel.getInputStream().read() == 42,
                        "proxy tunnel did not carry server bytes");
            }
            server.join(4000);
            require(!server.isAlive(), "proxy test server did not finish");
            if (serverFailure[0] != null)
                throw new AssertionError("proxy server check failed", serverFailure[0]);
            if (!config.delete()) config.deleteOnExit();
            System.out.println("PASS: " + type + " authenticated CONNECT tunnel");
        }
    }

    private static void checkSocks(Socket peer) throws Exception {
        InputStream input = peer.getInputStream();
        OutputStream output = peer.getOutputStream();
        require(input.read() == 5 && input.read() == 2
                        && input.read() == 0 && input.read() == 2,
                "SOCKS5 auth methods were not offered");
        output.write(new byte[]{5, 2});
        output.flush();
        require(input.read() == 1 && input.read() == 10,
                "SOCKS5 username length was incorrect");
        byte[] user = readFully(input, 10);
        require("smoke-user".equals(new String(user, StandardCharsets.UTF_8)),
                "SOCKS5 username was incorrect");
        require(input.read() == 10, "SOCKS5 password length was incorrect");
        byte[] pass = readFully(input, 10);
        require("smoke-pass".equals(new String(pass, StandardCharsets.UTF_8)),
                "SOCKS5 password was incorrect");
        output.write(new byte[]{1, 0});
        output.flush();
        require(input.read() == 5 && input.read() == 1 && input.read() == 0
                        && input.read() == 3,
                "SOCKS5 CONNECT header was incorrect");
        int hostLength = input.read();
        require("example.invalid".equals(
                new String(readFully(input, hostLength), StandardCharsets.UTF_8)),
                "SOCKS5 target host was incorrect");
        require(input.read() == 1 && input.read() == 187,
                "SOCKS5 target port was incorrect");
        output.write(new byte[]{5, 0, 0, 1, 127, 0, 0, 1, 0, 80});
        output.flush();
    }

    private static void checkHttp(Socket peer) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        InputStream input = peer.getInputStream();
        int matched = 0;
        while (bytes.size() < 4096 && matched < 4) {
            int value = input.read();
            require(value >= 0, "HTTP proxy closed before CONNECT");
            bytes.write(value);
            if ((matched == 0 || matched == 2) && value == '\r') matched++;
            else if ((matched == 1 || matched == 3) && value == '\n') matched++;
            else matched = value == '\r' ? 1 : 0;
        }
        String request = new String(bytes.toByteArray(), StandardCharsets.ISO_8859_1);
        require(request.startsWith("CONNECT example.invalid:443 HTTP/1.1\r\n"),
                "HTTP CONNECT target was incorrect");
        require(request.contains("Proxy-Authorization: Basic c21va2UtdXNlcjpzbW9rZS1wYXNz\r\n"),
                "HTTP proxy authentication was not encoded correctly");
        peer.getOutputStream().write("HTTP/1.1 200 Connection established\r\n\r\n"
                .getBytes(StandardCharsets.ISO_8859_1));
        peer.getOutputStream().flush();
    }

    private static byte[] readFully(InputStream input, int length) throws Exception {
        byte[] bytes = new byte[length];
        int offset = 0;
        while (offset < length) {
            int count = input.read(bytes, offset, length - offset);
            require(count >= 0, "proxy handshake ended early");
            offset += count;
        }
        return bytes;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
