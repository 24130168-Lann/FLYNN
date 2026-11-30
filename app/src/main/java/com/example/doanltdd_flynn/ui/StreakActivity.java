package com.example.trangcanhan;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import java.time.LocalDate;
import java.util.List;

public class StreakActivity extends AppCompatActivity {
    private StreakManager sm;
    private TextView tvCurrent, tvBest, tvStatus;
    private LinearLayout layoutWeek, layoutHistory, layoutRest;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_streak);
        sm = new StreakManager(this);
        tvCurrent = findViewById(R.id.tvCurrent);
        tvBest = findViewById(R.id.tvBest);
        tvStatus = findViewById(R.id.tvStatus);
        layoutWeek = findViewById(R.id.layoutWeek);
        layoutHistory = findViewById(R.id.layoutHistory);
        layoutRest = findViewById(R.id.layoutRest);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCare).setOnClickListener(v -> run(sm.care()));
        findViewById(R.id.btnMissed).setOnClickListener(v -> run(sm.simulateMissedThenCare()));
        findViewById(R.id.btnHarvest).setOnClickListener(v -> run(sm.harvest()));
        findViewById(R.id.btnAdd).setOnClickListener(v -> run(sm.addPlant()));
        findViewById(R.id.btnAddFromRest).setOnClickListener(v -> run(sm.addPlant()));
        render();
    }

    private void run(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        render();
    }

    private void render() {
        boolean rest = sm.isResting();
        tvCurrent.setText(String.valueOf(sm.current()));
        tvBest.setText(String.valueOf(sm.best()));
        tvStatus.setText(rest ? "Tạm nghỉ" : "Hoạt động");
        tvStatus.setBackgroundResource(rest ? R.drawable.bg_badge_rest : R.drawable.bg_badge_on);
        layoutRest.setVisibility(rest ? View.VISIBLE : View.GONE);

        // Dải 7 ngày
        layoutWeek.removeAllViews();
        boolean[] days = sm.last7();
        String[] names = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
        for (int i = 0; i < 7; i++) {
            LocalDate d = LocalDate.now().minusDays(6 - i);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView label = new TextView(this);
            label.setText(i == 6 ? "Nay" : names[d.getDayOfWeek().getValue() % 7]);
            label.setTextSize(11);
            label.setTextColor(ContextCompat.getColor(this, R.color.flynn_mute));
            TextView dot = new TextView(this);
            int size = (int) (30 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.topMargin = 6;
            dot.setLayoutParams(lp);
            dot.setGravity(Gravity.CENTER);
            dot.setText(days[i] ? "✓" : "");
            dot.setTextColor(0xFFFFFFFF);
            dot.setBackgroundResource(days[i] ? R.drawable.bg_dot_on : R.drawable.bg_dot_off);
            col.addView(label);
            col.addView(dot);
            layoutWeek.addView(col);
        }

        // Lịch sử chuỗi
        layoutHistory.removeAllViews();
        List<String[]> hist = sm.history();
        for (String[] h : hist) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 18, 0, 18);
            TextView date = tv(h[0], true, R.color.flynn_ink);
            date.setLayoutParams(new LinearLayout.LayoutParams(150, LinearLayout.LayoutParams.WRAP_CONTENT));
            TextView act = tv(h[1] + "\n" + h[3], false, R.color.flynn_ink);
            act.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView s = tv(h[2], true, h[3].equals("Tạm nghỉ") ? R.color.flynn_warn : R.color.flynn_green);
            row.addView(date); row.addView(act); row.addView(s);
            layoutHistory.addView(row);
        }
    }

    private TextView tv(String text, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13);
        t.setTextColor(ContextCompat.getColor(this, color));
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }
}
