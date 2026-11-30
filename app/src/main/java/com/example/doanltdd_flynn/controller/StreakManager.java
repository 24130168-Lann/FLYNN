package com.example.trangcanhan;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Logic chuỗi chăm sóc theo báo cáo nghiệp vụ (mục f, g; quy tắc A10, A12, A13).
 * - Chăm hôm qua: +1. Đã chăm hôm nay: không tăng. Bỏ lỡ > 1 ngày: đặt lại 1.
 * - Thu hoạch cây được tính là một lần chăm sóc.
 * - Không còn cây Đang trồng: Tạm nghỉ, giữ nguyên chuỗi hiện tại và dài nhất.
 */
public class StreakManager {
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("dd/MM");
    private final SharedPreferences sp;

    public StreakManager(Context c) {
        sp = AppPrefs.get(c);
        if (!sp.getBoolean("s_init", false)) seed();
    }

    /** Dữ liệu mẫu giống bản thiết kế. Xóa hàm này khi nối dữ liệu thật. */
    private void seed() {
        LocalDate t = LocalDate.now();
        Set<String> days = new HashSet<>();
        for (int i = 1; i <= 6; i++) days.add(t.minusDays(i).toString());
        sp.edit().putBoolean("s_init", true).putInt("s_cur", 7).putInt("s_best", 22)
                .putInt("s_grow", 3).putBoolean("s_rest", false)
                .putString("s_last", t.minusDays(1).toString())
                .putStringSet("s_days", days).apply();
        addHistory("Chăm sóc cây", 6, "Hoạt động", t.minusDays(2));
        addHistory("Chăm sóc cây", 7, "Hoạt động", t.minusDays(1));
    }

    public int current() { return sp.getInt("s_cur", 0); }
    public int best() { return sp.getInt("s_best", 0); }
    public int growing() { return sp.getInt("s_grow", 0); }
    public boolean isResting() { return sp.getBoolean("s_rest", false); }
    public boolean careDoneToday() { return LocalDate.now().toString().equals(sp.getString("s_last", "")); }

    /** Trả về 7 ngày gần nhất, phần tử 6 là hôm nay. */
    public boolean[] last7() {
        Set<String> days = sp.getStringSet("s_days", new HashSet<>());
        boolean[] r = new boolean[7];
        for (int i = 0; i < 7; i++) r[i] = days.contains(LocalDate.now().minusDays(6 - i).toString());
        return r;
    }

    /** Mỗi phần tử: {ngày, hành động, chuỗi, trạng thái}. Mới nhất ở đầu. */
    public List<String[]> history() {
        List<String[]> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("s_hist", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new String[]{o.getString("d"), o.getString("a"), String.valueOf(o.getInt("s")), o.getString("st")});
            }
        } catch (Exception ignored) {}
        return out;
    }

    public String care() { return care("Chăm sóc cây"); }

    private String care(String action) {
        if (growing() < 1) return "Chưa có cây Đang trồng. Hãy thêm cây để chăm sóc.";
        LocalDate today = LocalDate.now();
        long gap = gapDays(today);
        if (gap == 0) return "Hôm nay bạn đã chăm sóc rồi, chuỗi không tăng thêm.";
        int cur = (gap == 1) ? current() + 1 : 1;
        markCare(cur, today);
        addHistory(action, cur, "Hoạt động", today);
        return "Chuỗi hiện tại: " + cur + " ngày";
    }

    /** Chỉ dùng để thử: giả lập bỏ lỡ 2 ngày rồi chăm sóc. */
    public String simulateMissedThenCare() {
        LocalDate today = LocalDate.now();
        Set<String> days = new HashSet<>(sp.getStringSet("s_days", new HashSet<>()));
        days.remove(today.toString());
        sp.edit().putString("s_last", today.minusDays(2).toString()).putStringSet("s_days", days).apply();
        return care("Chăm sóc sau khi bỏ lỡ");
    }

    public String harvest() {
        if (growing() < 1) return "Không còn cây Đang trồng để thu hoạch.";
        LocalDate today = LocalDate.now();
        long gap = gapDays(today);
        int cur = current();
        if (gap != 0) { // thu hoạch được tính là chăm sóc trong ngày
            cur = (gap == 1) ? cur + 1 : 1;
            markCare(cur, today);
        }
        int g = growing() - 1;
        boolean rest = (g == 0);
        sp.edit().putInt("s_grow", g).putBoolean("s_rest", rest).apply();
        addHistory("Thu hoạch cây, tính là chăm sóc", cur, rest ? "Tạm nghỉ" : "Hoạt động", today);
        return rest ? "Chuỗi chuyển sang Tạm nghỉ" : "Đã thu hoạch, tính là một lần chăm sóc";
    }

    public String addPlant() {
        LocalDate today = LocalDate.now();
        boolean wasRest = isResting() || growing() == 0;
        SharedPreferences.Editor e = sp.edit().putInt("s_grow", growing() + 1);
        if (wasRest) { // chuỗi tiếp tục: giữ nguyên, chưa tăng
            e.putBoolean("s_rest", false);
            if (gapDays(today) != 0) e.putString("s_last", today.toString());
        }
        e.apply();
        addHistory(wasRest ? "Thêm cây mới, chuỗi tiếp tục" : "Thêm cây mới", current(), "Hoạt động", today);
        return "Đã thêm cây";
    }

    private long gapDays(LocalDate today) {
        String last = sp.getString("s_last", null);
        return last == null ? -1 : ChronoUnit.DAYS.between(LocalDate.parse(last), today);
    }

    private void markCare(int cur, LocalDate today) {
        Set<String> days = new HashSet<>(sp.getStringSet("s_days", new HashSet<>()));
        days.add(today.toString());
        sp.edit().putInt("s_cur", cur).putInt("s_best", Math.max(best(), cur))
                .putString("s_last", today.toString()).putBoolean("s_rest", false)
                .putStringSet("s_days", days).apply();
    }

    private void addHistory(String action, int streak, String status, LocalDate d) {
        try {
            JSONArray old = new JSONArray(sp.getString("s_hist", "[]"));
            JSONArray n = new JSONArray();
            n.put(new JSONObject().put("d", d.format(SHOW)).put("a", action).put("s", streak).put("st", status));
            for (int i = 0; i < old.length() && i < 29; i++) n.put(old.get(i));
            sp.edit().putString("s_hist", n.toString()).apply();
        } catch (Exception ignored) {}
    }
}