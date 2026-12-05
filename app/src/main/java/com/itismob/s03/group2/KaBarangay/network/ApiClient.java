package com.itismob.s03.group2.KaBarangay.network;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Minimal client for the KaBarangay auth API (no extra Gradle dependencies).
 *   POST /api/auth/register  { firstName, lastName, email, password, idPath? }
 *   POST /api/auth/login     { email, password }
 * Callbacks always run on the main thread.
 */
public final class ApiClient {

    /**
     * 10.0.2.2 reaches the host machine from the Android emulator.
     * On a physical phone use your computer's LAN IP, e.g. http://192.168.1.10:3000
     */
    public static final String BASE_URL = "http://10.0.2.2:3000";

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Callback {
        /** Full JSON body of a {success:true} response. */
        void onSuccess(JSONObject body);

        /** Server message (e.g. "Invalid email or password") or a network error. */
        void onError(String message, boolean networkError);
    }

    private ApiClient() { }

    public static void register(String firstName, String lastName, String email,
                                String password, String idPath, Callback cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("firstName", firstName);
            body.put("lastName", lastName);
            body.put("email", email);
            body.put("password", password);
            if (idPath != null && !idPath.isEmpty()) body.put("idPath", idPath);
        } catch (JSONException e) {
            cb.onError(e.getMessage(), false);
            return;
        }
        post("/api/auth/register", body, cb);
    }

    public static void login(String email, String password, Callback cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password", password);
        } catch (JSONException e) {
            cb.onError(e.getMessage(), false);
            return;
        }
        post("/api/auth/login", body, cb);
    }

    private static void post(String path, JSONObject json, Callback cb) {
        IO.execute(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(BASE_URL + path).openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setRequestProperty("Accept", "application/json");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                String raw = stream == null ? "" : readAll(stream);

                JSONObject body;
                try {
                    body = new JSONObject(raw);
                } catch (JSONException e) {
                    deliverError(cb, "Unexpected server response (" + code + ")", false);
                    return;
                }

                if (code < 400 && body.optBoolean("success", false)) {
                    MAIN.post(() -> cb.onSuccess(body));
                } else {
                    deliverError(cb, body.optString("message", "Something went wrong (" + code + ")"), false);
                }
            } catch (IOException e) {
                deliverError(cb, "Can't reach the server. Check your connection.", true);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void deliverError(Callback cb, String msg, boolean network) {
        MAIN.post(() -> cb.onError(msg, network));
    }

    private static String readAll(InputStream in) throws IOException {
        try (InputStream is = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }
}
