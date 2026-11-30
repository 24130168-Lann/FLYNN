package com.example.trangcanhan;

import android.content.Context;
import android.content.SharedPreferences;

/** Nơi lưu dữ liệu demo bằng SharedPreferences. Khi có backend (Firebase/Room) thì thay thế lớp này. */
public final class AppPrefs {
    public static final String NAME = "name", EMAIL = "email", LOGGED_IN = "logged_in",
            REM_ON = "rem_on", REM_H = "rem_h", REM_M = "rem_m", DARK = "dark",
            AVATAR = "avatar_path", POSTS = "posts";

    private AppPrefs() {}

    public static SharedPreferences get(Context c) {
        return c.getApplicationContext().getSharedPreferences("flynn_prefs", Context.MODE_PRIVATE);
    }
}
