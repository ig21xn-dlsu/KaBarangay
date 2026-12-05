package com.itismob.s03.group2.KaBarangay.network;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.List;

/**
 * Minimal client for the KaBarangay API (no extra Gradle dependencies).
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

    public static void postAuthenticatedJson(String path, JSONObject json, String token, Callback cb) {
        post(path, json, token, cb);
    }

    public static void getAuthenticatedJson(String path, String token, Callback cb) {
        if (token == null || token.trim().isEmpty()) {
            deliverError(cb, "Please log in again to view your requests.", false);
            return;
        }

        IO.execute(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(BASE_URL + path).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Accept", "application/json");
                handleResponse(conn, cb);
            } catch (IOException e) {
                deliverError(cb, "Can't reach the server. Check your connection.", true);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public static void createComplaint(Context context, String complaintType, String description,
                                       List<Uri> imageUris, String token, Callback cb) {
        if (token == null || token.trim().isEmpty()) {
            deliverError(cb, "Please log in again before submitting a complaint.", false);
            return;
        }

        if (imageUris != null && imageUris.size() > 5) {
            deliverError(cb, "Maximum of 5 images allowed.", false);
            return;
        }

        IO.execute(() -> {
            List<byte[]> imageBytesList = new java.util.ArrayList<>();
            List<String> mimeTypes = new java.util.ArrayList<>();
            List<String> fileNames = new java.util.ArrayList<>();

            if (imageUris != null) {
                for (int i = 0; i < imageUris.size(); i++) {
                    Uri uri = imageUris.get(i);
                    String mimeType = context.getContentResolver().getType(uri);
                    if (!"image/jpeg".equals(mimeType)
                            && !"image/png".equals(mimeType)
                            && !"image/webp".equals(mimeType)) {
                        deliverError(cb, "Only JPG, PNG, or WebP images are allowed.", false);
                        return;
                    }

                    byte[] bytes;
                    try (InputStream input = context.getContentResolver().openInputStream(uri)) {
                        if (input == null) {
                            deliverError(cb, "Unable to read one of the selected images.", false);
                            return;
                        }
                        bytes = readBounded(input, 5 * 1024 * 1024);
                    } catch (IOException e) {
                        deliverError(cb, "Each image must be 5 MB or smaller.", false);
                        return;
                    }

                    String ext = ".jpg";
                    if ("image/png".equals(mimeType)) ext = ".png";
                    else if ("image/webp".equals(mimeType)) ext = ".webp";

                    imageBytesList.add(bytes);
                    mimeTypes.add(mimeType);
                    fileNames.add("complaint_" + (i + 1) + ext);
                }
            }

            String boundary = "KaBarangay-" + UUID.randomUUID();
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(BASE_URL + "/api/complaints").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(30000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                try (DataOutputStream out = new DataOutputStream(conn.getOutputStream())) {
                    writeTextPart(out, boundary, "complaintType", complaintType);
                    writeTextPart(out, boundary, "description", description);

                    for (int i = 0; i < imageBytesList.size(); i++) {
                        out.writeBytes("--" + boundary + "\r\n");
                        out.writeBytes("Content-Disposition: form-data; name=\"images\"; filename=\""
                                + fileNames.get(i) + "\"\r\n");
                        out.writeBytes("Content-Type: " + mimeTypes.get(i) + "\r\n\r\n");
                        out.write(imageBytesList.get(i));
                        out.writeBytes("\r\n");
                    }

                    out.writeBytes("--" + boundary + "--\r\n");
                }

                handleResponse(conn, cb);
            } catch (IOException e) {
                deliverError(cb, "Can't reach the server. Check your connection.", true);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public static void getHotlines(Callback cb) {
        new Thread(() -> {
            android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
            java.net.HttpURLConnection conn = null;
            try {
                java.net.URL url = new java.net.URL(BASE_URL + "/api/hotlines");
                conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Accept", "application/json");

                int status = conn.getResponseCode();
                java.io.InputStream stream = (status >= 200 && status < 300)
                        ? conn.getInputStream()
                        : conn.getErrorStream();

                StringBuilder sb = new StringBuilder();
                if (stream != null) {
                    try (java.io.BufferedReader reader = new java.io.BufferedReader(
                            new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            sb.append(line);
                        }
                    }
                }

                JSONObject json = new JSONObject(sb.toString());
                if (status >= 200 && status < 300) {
                    mainHandler.post(() -> cb.onSuccess(json));
                } else {
                    String msg = json.optString("message", "Failed to load hotlines.");
                    mainHandler.post(() -> cb.onError(msg, false));
                }
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : "Network error.";
                mainHandler.post(() -> cb.onError(msg, true));
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    public static void createDocumentRequest(Context context, String docType, String receiptNumber,
                                             Uri receiptUri, String token, Callback cb) {
        if (token == null || token.trim().isEmpty()) {
            deliverError(cb, "Please log in again before submitting your request.", false);
            return;
        }

        IO.execute(() -> {
            String mimeType = context.getContentResolver().getType(receiptUri);
            if (!"image/jpeg".equals(mimeType)
                    && !"image/png".equals(mimeType)
                    && !"image/webp".equals(mimeType)) {
                deliverError(cb, "Receipt image must be JPG, PNG, or WebP.", false);
                return;
            }

            byte[] imageBytes;
            try (InputStream input = context.getContentResolver().openInputStream(receiptUri)) {
                if (input == null) {
                    deliverError(cb, "Unable to read the selected receipt image.", false);
                    return;
                }
                imageBytes = readBounded(input, 5 * 1024 * 1024);
            } catch (IOException e) {
                deliverError(cb, e.getMessage(), false);
                return;
            }

            String fileName = "receipt";
            if ("image/jpeg".equals(mimeType)) fileName += ".jpg";
            else if ("image/png".equals(mimeType)) fileName += ".png";
            else fileName += ".webp";

            String boundary = "KaBarangay-" + UUID.randomUUID();
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(BASE_URL + "/api/document-requests").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(30000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                try (DataOutputStream out = new DataOutputStream(conn.getOutputStream())) {
                    writeTextPart(out, boundary, "docType", docType);
                    writeTextPart(out, boundary, "receiptNumber", receiptNumber);
                    out.writeBytes("--" + boundary + "\r\n");
                    out.writeBytes("Content-Disposition: form-data; name=\"receipt\"; filename=\"" + fileName + "\"\r\n");
                    out.writeBytes("Content-Type: " + mimeType + "\r\n\r\n");
                    out.write(imageBytes);
                    out.writeBytes("\r\n--" + boundary + "--\r\n");
                }

                handleResponse(conn, cb);
            } catch (IOException e) {
                deliverError(cb, "Can't reach the server. Check your connection.", true);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void post(String path, JSONObject json, Callback cb) {
        post(path, json, null, cb);
    }

    private static void post(String path, JSONObject json, String token, Callback cb) {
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
                if (token != null && !token.trim().isEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.toString().getBytes(StandardCharsets.UTF_8));
                }

                handleResponse(conn, cb);
            } catch (IOException e) {
                deliverError(cb, "Can't reach the server. Check your connection.", true);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void handleResponse(HttpURLConnection conn, Callback cb) throws IOException {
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
    }

    private static void writeTextPart(DataOutputStream out, String boundary, String name, String value)
            throws IOException {
        out.writeBytes("--" + boundary + "\r\n");
        out.writeBytes("Content-Disposition: form-data; name=\"" + name + "\"\r\n");
        out.writeBytes("Content-Type: text/plain; charset=UTF-8\r\n\r\n");
        out.write(value.getBytes(StandardCharsets.UTF_8));
        out.writeBytes("\r\n");
    }

    private static void deliverError(Callback cb, String msg, boolean network) {
        MAIN.post(() -> cb.onError(msg, network));
    }

    private static byte[] readBounded(InputStream input, int maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > maxBytes) {
                throw new IOException("Receipt image must be 5 MB or smaller.");
            }
            out.write(buffer, 0, count);
        }
        return out.toByteArray();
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
