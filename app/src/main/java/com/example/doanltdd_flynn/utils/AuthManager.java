package com.example.doanltdd_flynn.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Đăng nhập GIẢ LẬP lưu trong máy (SharedPreferences), không dùng Firebase Auth.
 * Tài khoản đăng ký được lưu cục bộ; phiên đăng nhập là email đang đăng nhập
 */
public final class AuthManager {

    private static final String PREFS = "flynn_auth";
    private static final String KEY_ACCOUNTS = "accounts";
    private static final String KEY_SESSION = "session_email";

    public static final int FIELD_NONE = 0;
    public static final int FIELD_NAME = 1;
    public static final int FIELD_EMAIL = 2;
    public static final int FIELD_PASSWORD = 3;

    /** Kết quả đăng nhập / đăng ký. */
    public static final class Result {
        public final boolean ok;
        public final int field;      // ô nhập cần hiện lỗi
        public final String message;

        private Result(boolean ok, int field, String message) {
            this.ok = ok;
            this.field = field;
            this.message = message;
        }

        static Result success() { return new Result(true, FIELD_NONE, null); }
        static Result error(int field, String message) { return new Result(false, field, message); }
    }

    private AuthManager() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String norm(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private static JSONObject accounts(Context c) {
        try {
            return new JSONObject(prefs(c).getString(KEY_ACCOUNTS, "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    public static Result register(Context c, String name, String email, String password) {
        String key = norm(email);
        JSONObject all = accounts(c);
        if (all.has(key)) {
            return Result.error(FIELD_EMAIL, "Email này đã được đăng ký");
        }
        try {
            JSONObject acc = new JSONObject();
            acc.put("name", name.trim());
            acc.put("password", password);
            all.put(key, acc);
        } catch (JSONException e) {
            return Result.error(FIELD_NONE, "Không thể lưu tài khoản");
        }
        prefs(c).edit()
                .putString(KEY_ACCOUNTS, all.toString())
                .putString(KEY_SESSION, key) // đăng ký xong vào luôn
                .apply();
        return Result.success();
    }

    public static Result login(Context c, String email, String password) {
        String key = norm(email);
        JSONObject acc = accounts(c).optJSONObject(key);
        if (acc == null) {
            return Result.error(FIELD_EMAIL, "Email chưa được đăng ký");
        }
        if (!acc.optString("password").equals(password)) {
            return Result.error(FIELD_PASSWORD, "Mật khẩu không đúng");
        }
        prefs(c).edit().putString(KEY_SESSION, key).apply();
        return Result.success();
    }

    public static void signOut(Context c) {
        prefs(c).edit().remove(KEY_SESSION).apply();
    }

    public static boolean isGuest(Context c) {
        return prefs(c).getString(KEY_SESSION, null) == null;
    }

    /** Mã người dùng ổn định theo email, hoặc null nếu là khách. */
    public static String getUid(Context c) {
        String email = prefs(c).getString(KEY_SESSION, null);
        return email == null ? null : "local_" + email.replaceAll("[^a-z0-9]", "_");
    }

    public static String getEmail(Context c) {
        return prefs(c).getString(KEY_SESSION, null);
    }

    public static String getName(Context c) {
        String email = getEmail(c);
        if (email == null) return "Khách";
        JSONObject acc = accounts(c).optJSONObject(email);
        String name = acc == null ? "" : acc.optString("name", "").trim();
        if (!name.isEmpty()) return name;
        return email.contains("@") ? email.substring(0, email.indexOf('@')) : "Người dùng Flynn";
    }
}