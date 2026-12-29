package org.recompile.freej2me.lite;

import android.content.Context;
import android.util.AtomicFile;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** App-private proxy profiles; credentials never enter logs or shared storage. */
final class NetworkProxyLibrary {
    private static final String FILE_NAME = "network-profiles.json";

    private NetworkProxyLibrary() { }

    static final class Profile {
        final String id;
        final String name;
        final String type;
        final String host;
        final int port;
        final String username;
        final String password;

        Profile(String id, String name, String type, String host, int port,
                String username, String password) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.host = host;
            this.port = port;
            this.username = username == null ? "" : username;
            this.password = password == null ? "" : password;
        }

        boolean hasCredentials() { return !username.isEmpty(); }
    }

    static List<Profile> all(Context context) throws IOException {
        JSONArray stored = read(context);
        ArrayList<Profile> profiles = new ArrayList<>();
        for (int index = 0; index < stored.length(); index++) {
            JSONObject value = stored.optJSONObject(index);
            if (value == null) continue;
            String id = value.optString("id", "");
            String name = value.optString("name", "");
            String type = value.optString("type", "");
            String host = value.optString("host", "");
            int port = value.optInt("port", 0);
            if (id.isEmpty() || name.isEmpty()
                    || !("socks5".equals(type) || "http".equals(type))
                    || host.isEmpty() || port < 1 || port > 65535) {
                throw new IOException("Hồ sơ proxy đã lưu không hợp lệ.");
            }
            profiles.add(new Profile(id, name, type, host, port,
                    value.optString("username", ""), value.optString("password", "")));
        }
        return profiles;
    }

    static Profile find(Context context, String id) throws IOException {
        if (id == null || id.isEmpty() || "direct".equals(id)) return null;
        for (Profile profile : all(context)) if (profile.id.equals(id)) return profile;
        return null;
    }

    static Profile save(Context context, String id, String name, String type, String host,
            int port, String username, String password) throws IOException {
        String cleanName = name == null ? "" : name.trim();
        String cleanHost = host == null ? "" : host.trim();
        String cleanType = type == null ? "" : type.trim().toLowerCase(java.util.Locale.ROOT);
        if (cleanName.isEmpty()) throw new IllegalArgumentException("Nhập tên cấu hình mạng.");
        if (cleanHost.isEmpty()) throw new IllegalArgumentException("Nhập địa chỉ IP hoặc Host.");
        for (int index = 0; index < cleanHost.length(); index++) {
            if (Character.isWhitespace(cleanHost.charAt(index)))
                throw new IllegalArgumentException("Địa chỉ Host không được chứa khoảng trắng.");
        }
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Port phải từ 1 đến 65535.");
        if (!"socks5".equals(cleanType) && !"http".equals(cleanType))
            throw new IllegalArgumentException("Chọn SOCKS5 hoặc HTTP CONNECT.");
        String cleanUsername = username == null ? "" : username.trim();
        String cleanPassword = password == null ? "" : password;
        if (cleanUsername.isEmpty() != cleanPassword.isEmpty())
            throw new IllegalArgumentException("Nhập cả tài khoản và mật khẩu, hoặc để trống cả hai.");
        String cleanId = id == null || id.isEmpty() ? "proxy:" + UUID.randomUUID() : id;
        JSONArray previous = read(context);
        for (int index = 0; index < previous.length(); index++) {
            JSONObject value = previous.optJSONObject(index);
            if (value == null) continue;
            if (cleanId.equals(value.optString("id"))) continue;
            if (cleanName.equalsIgnoreCase(value.optString("name", "").trim()))
                throw new IllegalArgumentException("Tên cấu hình mạng đã được sử dụng.");
        }
        Profile profile = new Profile(cleanId, cleanName, cleanType, cleanHost, port,
                cleanUsername, cleanPassword);
        JSONArray updated = new JSONArray();
        boolean replaced = false;
        for (int index = 0; index < previous.length(); index++) {
            JSONObject value = previous.optJSONObject(index);
            if (value == null || cleanId.equals(value.optString("id"))) {
                if (value != null) replaced = true;
                continue;
            }
            updated.put(value);
        }
        if (!replaced && id != null && !id.isEmpty())
            throw new IOException("Không tìm thấy cấu hình mạng cần sửa.");
        updated.put(encode(profile));
        write(context, updated);
        return profile;
    }

    static void delete(Context context, String id) throws IOException {
        JSONArray previous = read(context);
        JSONArray updated = new JSONArray();
        boolean found = false;
        for (int index = 0; index < previous.length(); index++) {
            JSONObject value = previous.optJSONObject(index);
            if (value == null) continue;
            if (id != null && id.equals(value.optString("id"))) found = true;
            else updated.put(value);
        }
        if (!found) throw new IOException("Không tìm thấy cấu hình mạng cần xóa.");
        write(context, updated);
    }

    static String suggestedName(Context context) throws IOException {
        List<Profile> profiles = all(context);
        int number = 1;
        while (true) {
            String name = AppLocalization.text(context, "Cấu hình mạng") + " " + number;
            boolean used = false;
            for (Profile profile : profiles)
                if (name.equalsIgnoreCase(profile.name)) used = true;
            if (!used) return name;
            number++;
        }
    }

    static File writeRuntimeConfig(Context context, String id, String sessionId)
            throws IOException {
        Profile profile = find(context, id);
        // A profile deleted from the manager leaves old game selections pointing at its ID.
        // Treat those selections as direct, which is also what the picker displays.
        if (profile == null) id = "direct";
        File directory = new File(context.getCacheDir(), "network-profiles");
        if (!directory.isDirectory() && !directory.mkdirs())
            throw new IOException("Không thể tạo cấu hình mạng tạm.");
        File target = new File(directory, (sessionId == null ? "session" : sessionId)
                + ".properties");
        java.util.Properties properties = new java.util.Properties();
        properties.setProperty("type", profile == null ? "direct" : profile.type);
        properties.setProperty("host", profile == null ? "" : profile.host);
        properties.setProperty("port", Integer.toString(profile == null ? 0 : profile.port));
        properties.setProperty("username", profile == null ? "" : profile.username);
        properties.setProperty("password", profile == null ? "" : profile.password);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        properties.store(bytes, null);
        AtomicFile atomic = new AtomicFile(target);
        java.io.FileOutputStream output = null;
        try {
            output = atomic.startWrite();
            output.write(bytes.toByteArray());
            output.flush();
            atomic.finishWrite(output);
        } catch (IOException error) {
            if (output != null) atomic.failWrite(output);
            throw error;
        }
        target.setReadable(false, false);
        target.setReadable(true, true);
        target.setWritable(false, false);
        target.setWritable(true, true);
        return target;
    }

    private static JSONObject encode(Profile profile) throws IOException {
        JSONObject value = new JSONObject();
        try {
            value.put("id", profile.id);
            value.put("name", profile.name);
            value.put("type", profile.type);
            value.put("host", profile.host);
            value.put("port", profile.port);
            value.put("username", profile.username);
            value.put("password", profile.password);
            return value;
        } catch (JSONException error) {
            throw new IOException("Không thể lưu cấu hình mạng.", error);
        }
    }

    private static JSONArray read(Context context) throws IOException {
        File file = new File(new File(context.getFilesDir(), "network"), FILE_NAME);
        if (!GameStorage.hasAtomicFile(file)) return new JSONArray();
        try (InputStream input = new AtomicFile(file).openRead();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) >= 0) output.write(buffer, 0, count);
            return new JSONArray(new String(output.toByteArray(), StandardCharsets.UTF_8));
        } catch (JSONException error) {
            throw new IOException("Không thể đọc danh sách cấu hình mạng.", error);
        }
    }

    private static void write(Context context, JSONArray values) throws IOException {
        File file = new File(new File(context.getFilesDir(), "network"), FILE_NAME);
        File parent = file.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs())
            throw new IOException("Không thể tạo thư mục cấu hình mạng.");
        AtomicFile atomic = new AtomicFile(file);
        java.io.FileOutputStream output = null;
        try {
            output = atomic.startWrite();
            output.write(values.toString().getBytes(StandardCharsets.UTF_8));
            output.flush();
            atomic.finishWrite(output);
        } catch (IOException error) {
            if (output != null) atomic.failWrite(output);
            throw error;
        }
    }
}
