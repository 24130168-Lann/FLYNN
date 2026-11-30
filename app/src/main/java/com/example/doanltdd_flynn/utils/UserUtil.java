package com.example.doanltdd_flynn.utils;

import com.google.firebase.auth.FirebaseUser;

public final class UserUtil {
    private UserUtil() {
    }

    // Tên hiển thị của người đăng bài / bình luận
    public static String displayName(FirebaseUser user) {
        if (user == null) return "Khách";
        String name = user.getDisplayName();
        if (name != null && !name.trim().isEmpty()) return name.trim();
        String email = user.getEmail();
        if (email != null && email.contains("@")) return email.substring(0, email.indexOf('@'));
        return "Người dùng Flynn";
    }
}
