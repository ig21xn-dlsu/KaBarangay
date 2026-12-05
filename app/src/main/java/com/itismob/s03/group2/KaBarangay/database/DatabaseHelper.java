package com.itismob.s03.group2.KaBarangay.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.itismob.s03.group2.KaBarangay.models.UserModel;
import com.itismob.s03.group2.KaBarangay.utils.PasswordUtil;

import java.util.Locale;

/**
 * SQLite database for the portal. The signup screen writes to the users table;
 * the login screen (and later screens such as the user home) read from it.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "itismob_portal.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_USERS = "users";
    public static final String COL_ID = "id";
    public static final String COL_FULL_NAME = "full_name";
    public static final String COL_EMAIL = "email";
    public static final String COL_PHONE = "phone";
    public static final String COL_PUROK = "purok";
    public static final String COL_PASSWORD_HASH = "password_hash";
    public static final String COL_SALT = "salt";
    public static final String COL_CREATED_AT = "created_at";

    private static final String CREATE_TABLE_USERS =
            "CREATE TABLE " + TABLE_USERS + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_FULL_NAME + " TEXT NOT NULL, "
                    + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                    + COL_PHONE + " TEXT NOT NULL UNIQUE, "
                    + COL_PUROK + " TEXT, "
                    + COL_PASSWORD_HASH + " TEXT NOT NULL, "
                    + COL_SALT + " TEXT NOT NULL, "
                    + COL_CREATED_AT + " INTEGER NOT NULL)";

    public DatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_USERS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Add proper migrations here when the schema changes.
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    /** Converts +639171234567 / 639171234567 / 0917-123-4567 into 09171234567. */
    public static String normalizePhone(String raw) {
        String p = raw.replaceAll("[\\s\\-()]", "");
        if (p.startsWith("+63")) {
            p = "0" + p.substring(3);
        } else if (p.startsWith("63") && p.length() == 12) {
            p = "0" + p.substring(2);
        }
        return p;
    }

    public static boolean isValidPhone(String normalized) {
        return normalized.matches("^09\\d{9}$");
    }

    /** Inserts a new user, hashing the password. Returns the new row id or -1 on failure. */
    public long insertUser(String fullName, String email, String phone, String purok, String password) {
        String salt = PasswordUtil.generateSalt();
        ContentValues values = new ContentValues();
        values.put(COL_FULL_NAME, fullName.trim());
        values.put(COL_EMAIL, email.trim().toLowerCase(Locale.ROOT));
        values.put(COL_PHONE, normalizePhone(phone));
        values.put(COL_PUROK, purok == null ? "" : purok.trim());
        values.put(COL_SALT, salt);
        values.put(COL_PASSWORD_HASH, PasswordUtil.hash(password, salt));
        values.put(COL_CREATED_AT, System.currentTimeMillis());
        return getWritableDatabase().insert(TABLE_USERS, null, values);
    }

    public boolean isEmailTaken(String email) {
        return exists(COL_EMAIL, email.trim().toLowerCase(Locale.ROOT));
    }

    public boolean isPhoneTaken(String phone) {
        return exists(COL_PHONE, normalizePhone(phone));
    }

    private boolean exists(String column, String value) {
        Cursor c = getReadableDatabase().query(TABLE_USERS, new String[]{COL_ID},
                column + " = ?", new String[]{value}, null, null, null, "1");
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    /** Looks a user up by email (contains '@') or by mobile number. */
    public UserModel getUserByIdentifier(String identifier) {
        String id = identifier.trim();
        String column = id.contains("@") ? COL_EMAIL : COL_PHONE;
        String value = id.contains("@") ? id.toLowerCase(Locale.ROOT) : normalizePhone(id);
        Cursor c = getReadableDatabase().query(TABLE_USERS, null,
                column + " = ?", new String[]{value}, null, null, null, "1");
        try {
            return c.moveToFirst() ? fromCursor(c) : null;
        } finally {
            c.close();
        }
    }

    public UserModel getUserById(long userId) {
        Cursor c = getReadableDatabase().query(TABLE_USERS, null,
                COL_ID + " = ?", new String[]{String.valueOf(userId)}, null, null, null, "1");
        try {
            return c.moveToFirst() ? fromCursor(c) : null;
        } finally {
            c.close();
        }
    }

    /** Returns the user if the credentials are correct, otherwise null. */
    public UserModel authenticate(String identifier, String password) {
        UserModel user = getUserByIdentifier(identifier);
        if (user != null && PasswordUtil.verify(password, user.getSalt(), user.getPasswordHash())) {
            return user;
        }
        return null;
    }

    private UserModel fromCursor(Cursor c) {
        UserModel u = new UserModel();
        u.setId(c.getLong(c.getColumnIndexOrThrow(COL_ID)));
        u.setFullName(c.getString(c.getColumnIndexOrThrow(COL_FULL_NAME)));
        u.setEmail(c.getString(c.getColumnIndexOrThrow(COL_EMAIL)));
        u.setPhone(c.getString(c.getColumnIndexOrThrow(COL_PHONE)));
        u.setPurok(c.getString(c.getColumnIndexOrThrow(COL_PUROK)));
        u.setPasswordHash(c.getString(c.getColumnIndexOrThrow(COL_PASSWORD_HASH)));
        u.setSalt(c.getString(c.getColumnIndexOrThrow(COL_SALT)));
        u.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(COL_CREATED_AT)));
        return u;
    }
}
