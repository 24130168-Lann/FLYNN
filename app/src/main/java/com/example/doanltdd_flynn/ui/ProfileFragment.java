package com.example.doanltdd_flynn.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.doanltdd_flynn.LoginActivity;
import com.example.doanltdd_flynn.MainActivity;
import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.repository.LocalTestStore;
import com.example.doanltdd_flynn.utils.AuthManager;
import com.example.doanltdd_flynn.utils.ChuoiUtil;
import com.example.doanltdd_flynn.modell.StreakSummary;
import com.example.doanltdd_flynn.controller.PostController;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Tab Cá nhân: thông tin tài khoản, thống kê, đăng nhập / đăng xuất. */
public class ProfileFragment extends Fragment {

    private TextView tvName, tvEmail, tvGrowing, tvBest, tvPosts, tvStreakTag;
    private TextView tvLogoutLabel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_profile, container, false);

        tvName = v.findViewById(R.id.tvName);
        tvEmail = v.findViewById(R.id.tvEmail);
        tvGrowing = v.findViewById(R.id.tvGrowing);
        tvBest = v.findViewById(R.id.tvBest);
        tvPosts = v.findViewById(R.id.tvPosts);
        tvStreakTag = v.findViewById(R.id.tvStreakTag);

        View rowLogout = v.findViewById(R.id.rowLogout);
        tvLogoutLabel = (TextView) ((ViewGroup) rowLogout).getChildAt(0);

        v.findViewById(R.id.rowPosts).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), MyPostsActivity.class)));

        View.OnClickListener soon = x -> Toast.makeText(requireContext(),
                "Tính năng đang được phát triển", Toast.LENGTH_SHORT).show();
        v.findViewById(R.id.rowStreak).setOnClickListener(soon);
        v.findViewById(R.id.rowRemind).setOnClickListener(soon);
        v.findViewById(R.id.rowSettings).setOnClickListener(soon);

        rowLogout.setOnClickListener(x -> onLogoutClicked());
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        bind();
    }

    private void bind() {
        if (AuthManager.isGuest(requireContext())) {
            tvName.setText("Khách");
            tvEmail.setText("Đăng nhập để lưu cây và đăng bài");
            tvGrowing.setText("0");
            tvBest.setText("0");
            tvPosts.setText("0");
            tvStreakTag.setText("");
            tvLogoutLabel.setText("Đăng nhập");
            return;
        }

        tvName.setText(AuthManager.getName(requireContext()));
        tvEmail.setText(AuthManager.getEmail(requireContext()));
        tvLogoutLabel.setText("Đăng xuất");

        // Cây đang lưu cục bộ (LocalTestStore) nên thống kê tính từ đó
        StreakSummary s = ChuoiUtil.summarize(LocalTestStore.getPlants(), 0);
        tvGrowing.setText(String.valueOf(s.getTotalPlants()));
        tvBest.setText(String.valueOf(s.getMaxStreakRecord()));
        tvStreakTag.setText(s.getHoldingCount() + "/" + s.getTotalPlants() + " cây");

        new PostController().getMyPosts(AuthManager.getUid(requireContext()), posts -> {
            if (!isAdded()) return;
            tvPosts.setText(String.valueOf(posts == null ? 0 : posts.size()));
        }, e -> { });
    }

    private void onLogoutClicked() {
        if (AuthManager.isGuest(requireContext())) {
            startActivity(new Intent(requireContext(), LoginActivity.class));
            return;
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc muốn đăng xuất?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Đăng xuất", (d, w) -> {
                    AuthManager.signOut(requireContext());
                    Intent i = new Intent(requireContext(), MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                })
                .show();
    }
}
