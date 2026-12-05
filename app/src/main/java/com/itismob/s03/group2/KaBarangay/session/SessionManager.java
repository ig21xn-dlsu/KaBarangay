package com.itismob.s03.group2.KaBarangay.session;

import android.content.Context;
import android.content.SharedPreferences;

/** Stores the "Tandaan ang aking account" (remember me) session. */
public class SessionManager {

    private static final String PREFS_NAME = "itismob_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_REMEMBER = "remember_me";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(long userId, boolean remember) {
        prefs.edit().putLong(KEY_USER_ID, userId).putBoolean(KEY_REMEMBER, remember).apply();
    }

    /** True only when the user ticked "remember me" on a previous login. */
    public boolean hasRememberedSession() {
        return prefs.getBoolean(KEY_REMEMBER, false) && prefs.getLong(KEY_USER_ID, -1) != -1;
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1);
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
