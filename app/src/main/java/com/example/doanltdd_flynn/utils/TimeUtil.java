package com.example.doanltdd_flynn.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class TimeUtil {
    private TimeUtil() {
    }

    public static String timeAgo(long millis) {
        long diff = System.currentTimeMillis() - millis;
        if (diff < 60_000) return "Vừa xong";
        if (diff < 3_600_000) return (diff / 60_000) + " phút trước";
        if (diff < 86_400_000) return (diff / 3_600_000) + " giờ trước";
        if (diff < 7 * 86_400_000L) return (diff / 86_400_000L) + " ngày trước";

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        return sdf.format(new Date(millis));
    }
}
