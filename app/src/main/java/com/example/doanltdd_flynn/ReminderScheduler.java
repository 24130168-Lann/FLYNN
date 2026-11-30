package com.example.trangcanhan;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;

/** Đặt báo thức một lần cho lần nhắc kế tiếp. Receiver sẽ đặt lại cho ngày hôm sau. */
public final class ReminderScheduler {
    private ReminderScheduler() {}

    private static PendingIntent pending(Context c) {
        return PendingIntent.getBroadcast(c, 1001, new Intent(c, ReminderReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void cancel(Context c) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pending(c));
    }

    public static void schedule(Context c) {
        cancel(c);
        SharedPreferences sp = AppPrefs.get(c);
        if (!sp.getBoolean(AppPrefs.REM_ON, false)) return;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, sp.getInt(AppPrefs.REM_H, 7));
        cal.set(Calendar.MINUTE, sp.getInt(AppPrefs.REM_M, 0));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1);

        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        boolean exactOk = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        if (exactOk) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pending(c));
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pending(c)); // giờ nhắc có thể lệch vài phút
    }
}
