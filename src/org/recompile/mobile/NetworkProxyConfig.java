package org.recompile.mobile;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;
import javax.microedition.io.ProxyConnector;

/** Per-runtime outbound TCP proxy configuration supplied by the Android host. */
public final class NetworkProxyConfig {
    private static final String PROPERTY = "j2mex.network.proxy.config";
    private static volatile NetworkProxyConfig instance;

    public final String type;
    public final String host;
    public final int port;
    public final String username;
    public final String password;

    private NetworkProxyConfig(String type, String host, int port,
            String username, String password) {
        this.type = type;
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
    }

    public static NetworkProxyConfig get() throws IOException {
        NetworkProxyConfig cached = instance;
        if (cached != null) return cached;
        synchronized (NetworkProxyConfig.class) {
            cached = instance;
            if (cached != null) return cached;
            cached = load();
            instance = cached;
            return cached;
        }
    }

    public static synchronized void resetForRuntime() {
        ProxyConnector.resetRuntimeState();
        instance = null;
    }

    private static NetworkProxyConfig load() throws IOException {
        String path = System.getProperty(PROPERTY, "");
        if (path.isEmpty()) return new NetworkProxyConfig("direct", "", 0, "", "");
        Properties values = new Properties();
        try (FileInputStream input = new FileInputStream(path)) {
            values.load(input);
        }
        String type = values.getProperty("type", "direct").trim().toLowerCase();
        String host = values.getProperty("host", "").trim();
        int port;
        try {
            port = Integer.parseInt(values.getProperty("port", "0"));
        } catch (NumberFormatException error) {
            throw new IOException("Invalid proxy port in runtime configuration", error);
        }
        String username = values.getProperty("username", "");
        String password = values.getProperty("password", "");
        if ("direct".equals(type)) return new NetworkProxyConfig(type, "", 0, "", "");
        if (!"socks5".equals(type) && !"http".equals(type))
            throw new IOException("Unsupported proxy protocol: " + type);
        if (host.isEmpty() || port < 1 || port > 65535)
            throw new IOException("Invalid proxy host or port in runtime configuration");
        return new NetworkProxyConfig(type, host, port, username, password);
    }
}
