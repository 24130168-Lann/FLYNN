package com.example.trangcanhan;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Báo thức bị xóa khi khởi động lại máy, nên đặt lại tại đây. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) ReminderScheduler.schedule(ctx);
    }
}
