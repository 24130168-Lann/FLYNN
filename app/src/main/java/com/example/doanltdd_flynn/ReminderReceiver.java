package com.example.trangcanhan;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        StreakManager sm = new StreakManager(ctx);
        // Chỉ nhắc khi còn cây Đang trồng và hôm nay chưa chăm sóc
        if (!sm.isResting() && sm.growing() > 0 && !sm.careDoneToday()) {
            NotificationHelper.show(ctx, "Đến giờ chăm cây rồi! Giữ chuỗi " + sm.current() + " ngày nhé.");
        }
        ReminderScheduler.schedule(ctx); // đặt lại cho ngày mai
    }
}
