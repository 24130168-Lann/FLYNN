package com.example.trangcanhan;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class ProfileFragment extends Fragment {
    private ShapeableImageView imgAvatar;
    private TextView tvName, tvEmail, tvGrowing, tvBest, tvPosts, tvStreakTag, tvRemindTag;

    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::saveAvatar);

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = inf.inflate(R.layout.fragment_profile, c, false);
        imgAvatar = v.findViewById(R.id.imgAvatar);
        tvName = v.findViewById(R.id.tvName);
        tvEmail = v.findViewById(R.id.tvEmail);
        tvGrowing = v.findViewById(R.id.tvGrowing);
        tvBest = v.findViewById(R.id.tvBest);
        tvPosts = v.findViewById(R.id.tvPosts);
        tvStreakTag = v.findViewById(R.id.tvStreakTag);
        tvRemindTag = v.findViewById(R.id.tvRemindTag);

        imgAvatar.setOnClickListener(x -> pickImage.launch("image/*"));
        v.findViewById(R.id.btnBell).setOnClickListener(x -> open(ReminderActivity.class));
        v.findViewById(R.id.rowStreak).setOnClickListener(x -> open(StreakActivity.class));
        v.findViewById(R.id.rowRemind).setOnClickListener(x -> open(ReminderActivity.class));
        v.findViewById(R.id.rowPosts).setOnClickListener(x -> open(MyPostsActivity.class));
        v.findViewById(R.id.rowSettings).setOnClickListener(x -> open(SettingsActivity.class));
        v.findViewById(R.id.rowLogout).setOnClickListener(x -> confirmLogout());
        return v;
    }

    @Override public void onResume() { super.onResume(); refresh(); }

    private void open(Class<?> cls) { startActivity(new Intent(requireContext(), cls)); }

    private void refresh() {
        Context c = requireContext();
        SharedPreferences sp = AppPrefs.get(c);
        StreakManager sm = new StreakManager(c);
        tvName.setText(sp.getString(AppPrefs.NAME, "Khóm Ú"));
        tvEmail.setText(sp.getString(AppPrefs.EMAIL, "khomu@gmail.com"));
        tvGrowing.setText(String.valueOf(sm.growing()));
        tvBest.setText(String.valueOf(sm.best()));
        tvPosts.setText(String.valueOf(MyPostsActivity.load(c).size()));
        tvStreakTag.setText(sm.isResting() ? "Tạm nghỉ" : sm.current() + " ngày");
        tvRemindTag.setText(sp.getBoolean(AppPrefs.REM_ON, false)
                ? String.format("%02d:%02d", sp.getInt(AppPrefs.REM_H, 7), sp.getInt(AppPrefs.REM_M, 0)) : "Tắt");
        String path = sp.getString(AppPrefs.AVATAR, null);
        if (path != null && new File(path).exists()) {
            imgAvatar.setPadding(0, 0, 0, 0); // ảnh thật phủ kín khung tròn
            imgAvatar.setImageURI(Uri.fromFile(new File(path)));
        }
    }

    /** Sao chép ảnh vào bộ nhớ trong để vẫn dùng được sau khi quyền đọc URI hết hạn. */
    private void saveAvatar(Uri uri) {
        if (uri == null) return;
        try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
            File f = new File(requireContext().getFilesDir(), "avatar_" + System.currentTimeMillis() + ".jpg");
            try (OutputStream out = new FileOutputStream(f)) {
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            AppPrefs.get(requireContext()).edit().putString(AppPrefs.AVATAR, f.getAbsolutePath()).apply();
            refresh();
            Toast.makeText(requireContext(), "Đã đổi ảnh đại diện", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Không đọc được ảnh, hãy thử ảnh khác", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Đăng xuất khỏi Flynn?")
                .setMessage("Bạn cần đăng nhập lại để thêm cây, ghi nhật ký và đăng bài.")
                .setNegativeButton("Ở lại", null)
                .setPositiveButton("Đăng xuất", (d, w) -> logout())
                .show();
    }

    private void logout() {
        Context c = requireContext();
        AppPrefs.get(c).edit().putBoolean(AppPrefs.LOGGED_IN, false).apply();
        ReminderScheduler.cancel(c); // ngừng nhắc khi không có phiên đăng nhập
        Intent i = new Intent(c, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }
}