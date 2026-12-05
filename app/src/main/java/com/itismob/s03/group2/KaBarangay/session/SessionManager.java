package com.itismob.s03.group2.KaBarangay.session;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import com.itismob.s03.group2.KaBarangay.models.CitizenModel;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/** Stores the JWT + citizen returned by POST /api/auth/login. */
public class SessionManager {

    private static final String PREFS_NAME = "itismob_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_CITIZEN_ID = "citizen_id";
    private static final String KEY_FIRST_NAME = "first_name";
    private static final String KEY_LAST_NAME = "last_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_VERIFIED = "is_verified";
    private static final String KEY_REMEMBER = "remember_me";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(String token, CitizenModel citizen, boolean remember) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_CITIZEN_ID, citizen.getId())
                .putString(KEY_FIRST_NAME, citizen.getFirstName())
                .putString(KEY_LAST_NAME, citizen.getLastName())
                .putString(KEY_EMAIL, citizen.getEmail())
                .putBoolean(KEY_VERIFIED, citizen.isVerified())
                .putBoolean(KEY_REMEMBER, remember)
                .apply();
    }

    /** True only when "remember me" was ticked and the saved JWT hasn't expired. */
    public boolean hasRememberedSession() {
        String token = getToken();
        return prefs.getBoolean(KEY_REMEMBER, false) && token != null && !isExpired(token);
    }

    public String getToken() { return prefs.getString(KEY_TOKEN, null); }
    public String getCitizenId() { return prefs.getString(KEY_CITIZEN_ID, null); }
    public String getEmail() { return prefs.getString(KEY_EMAIL, ""); }
    public String getFirstName() { return prefs.getString(KEY_FIRST_NAME, ""); }
    public String getLastName() { return prefs.getString(KEY_LAST_NAME, ""); }
    public boolean isVerified() { return prefs.getBoolean(KEY_VERIFIED, false); }

    public String getFullName() {
        return (prefs.getString(KEY_FIRST_NAME, "") + " " + prefs.getString(KEY_LAST_NAME, "")).trim();
    }

    /** Value for the header of protected requests: "Authorization: Bearer <token>". */
    public String getAuthHeader() { return "Bearer " + getToken(); }

    public void clear() { prefs.edit().clear().apply(); }

    /** Reads the "exp" claim of the JWT locally (no signature check; the server does that). */
    private static boolean isExpired(String jwt) {
        try {
            String[] parts = jwt.split("\\.");
            if (parts.length < 2) return true;
            byte[] payload = Base64.decode(parts[1], Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            long exp = new JSONObject(new String(payload, StandardCharsets.UTF_8)).optLong("exp", 0);
            return exp == 0 || exp * 1000L <= System.currentTimeMillis();
        } catch (Exception e) {
            return true;
        }
    }
}
