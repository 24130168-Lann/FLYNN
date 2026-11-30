package com.example.trangcanhan;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

public class ReminderActivity extends AppCompatActivity {
    private SharedPreferences sp;
    private SwitchMaterial swRemind;
    private TextView tvTime, tvInfo;

    // Android 13+ cần xin quyền hiện thông báo
    private final ActivityResultLauncher<String> askNotif = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) Toast.makeText(this, "Bạn chưa cho phép thông báo nên sẽ không nhận được nhắc nhở.",
                        Toast.LENGTH_LONG).show();
            });

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_reminder);
        sp = AppPrefs.get(this);
        swRemind = findViewById(R.id.swRemind);
        tvTime = findViewById(R.id.tvTime);
        tvInfo = findViewById(R.id.tvRemInfo);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        swRemind.setChecked(sp.getBoolean(AppPrefs.REM_ON, false));
        swRemind.setOnCheckedChangeListener((v, on) -> {
            sp.edit().putBoolean(AppPrefs.REM_ON, on).apply();
            if (on) requestNotifPermission();
            ReminderScheduler.schedule(this);
            Toast.makeText(this, on ? "Đã bật nhắc nhở lúc " + timeText() : "Đã tắt nhắc nhở", Toast.LENGTH_SHORT).show();
            render();
        });
        tvTime.setOnClickListener(v -> {
            if (!swRemind.isChecked()) return;
            MaterialTimePicker p = new MaterialTimePicker.Builder()
                    .setTimeFormat(TimeFormat.CLOCK_24H)
                    .setHour(sp.getInt(AppPrefs.REM_H, 7)).setMinute(sp.getInt(AppPrefs.REM_M, 0))
                    .setTitleText("Giờ nhắc chăm cây").build();
            p.addOnPositiveButtonClickListener(x -> {
                sp.edit().putInt(AppPrefs.REM_H, p.getHour()).putInt(AppPrefs.REM_M, p.getMinute()).apply();
                ReminderScheduler.schedule(this);
                render();
                Toast.makeText(this, "Đã đặt giờ nhắc " + timeText(), Toast.LENGTH_SHORT).show();
            });
            p.show(getSupportFragmentManager(), "time");
        });
        findViewById(R.id.btnTest).setOnClickListener(v -> {
            requestNotifPermission();
            StreakManager sm = new StreakManager(this);
            NotificationHelper.show(this, sm.isResting() || sm.growing() < 1
                    ? "Bạn chưa có cây Đang trồng. Thêm cây để tiếp tục chuỗi."
                    : "Đến giờ chăm cây rồi! Giữ chuỗi " + sm.current() + " ngày nhé.");
        });
        render();
    }

    private void requestNotifPermission() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            askNotif.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private String timeText() {
        return String.format("%02d:%02d", sp.getInt(AppPrefs.REM_H, 7), sp.getInt(AppPrefs.REM_M, 0));
    }

    private void render() {
        boolean on = swRemind.isChecked();
        tvTime.setText(timeText());
        tvTime.setAlpha(on ? 1f : 0.4f);
        tvInfo.setText(on ? "Ứng dụng sẽ nhắc bạn lúc " + timeText() + " mỗi ngày, nếu bạn chưa chăm sóc."
                : "Bật nhắc nhở để chọn giờ.");
    }
}
