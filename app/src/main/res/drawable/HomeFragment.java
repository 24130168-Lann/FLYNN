package com.example.doanltdd_flynn.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.doanltdd_flynn.MainActivity;
import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.controller.MyPlantController;
import com.example.doanltdd_flynn.model.MyPlant;
import com.example.doanltdd_flynn.model.StreakSummary;
import com.example.doanltdd_flynn.utils.ChuoiUtil;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
public class HomeFragment extends Fragment {

    private boolean laKhach;

    private MyPlantController myPlantController;
    private TextView tvStreak;
    private TextView tvRecord;
    private TextView[] tvDays;
    private LinearLayout llMyPlants;
    private TextView tvNoPlants;

    private final List<MyPlant> danhSachCay = new ArrayList<>();

    public HomeFragment() {

    }

    private static boolean kiemTraKhach() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null || user.isAnonymous();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        laKhach = kiemTraKhach();

        return inflater.inflate(
                laKhach ? R.layout.fragment_home_guest : R.layout.fragment_home,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        myPlantController = new MyPlantController();

        TextView tvDate = view.findViewById(R.id.tvDate);
        TextView tvGreeting = view.findViewById(R.id.tvGreeting);
        TextView tvUserName = view.findViewById(R.id.tvUserName);
        EditText edtSearch = view.findViewById(R.id.edtSearch);

        capNhatNgayThang(tvDate);
        capNhatThongTinNguoiDung(tvUserName, tvGreeting);
        xuLyTimKiem(edtSearch);

        if (laKhach) {
            xuLyGiaoDienKhach(view);
        } else {
            xuLyGiaoDienNguoiDung(view);
        }

        xuLyKhuVucKhamPha(view);
    }


    @Override
    public void onResume() {
        super.onResume();

        if (kiemTraKhach() != laKhach) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).openFragment(R.id.nav_home);
            }
            return;
        }

        if (!laKhach) {
            taiDuLieuTrangChu();
        }
    }

    // ===================== HEADER =====================

    private void capNhatNgayThang(TextView tvDate) {

        if (tvDate == null) return;

        Locale locale = new Locale("vi", "VN");

        SimpleDateFormat sdf = new SimpleDateFormat(
                "EEEE, 'ngày' dd 'tháng' MM 'năm' yyyy",
                locale
        );

        String ngayHienTai = sdf.format(new Date());

        ngayHienTai = ngayHienTai.substring(0, 1).toUpperCase(locale)
                + ngayHienTai.substring(1);

        tvDate.setText(ngayHienTai);
    }

    private void capNhatThongTinNguoiDung(
            TextView tvUserName,
            TextView tvGreeting) {

        if (tvUserName == null || tvGreeting == null) return;

        String tenNguoiDung;

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (!laKhach && user != null) {

            String ten = user.getDisplayName();

            tenNguoiDung = (ten != null && !ten.trim().isEmpty())
                    ? ten.trim()
                    : "Bạn";

            tvUserName.setText(tenNguoiDung);

        } else {
            tenNguoiDung = "bạn";
        }

        int gioHienTai = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);

        String loiChao;

        if (gioHienTai >= 5 && gioHienTai < 12) {
            loiChao = "Chào buổi sáng bé điệu~ ";

        } else if (gioHienTai >= 12 && gioHienTai < 18) {
            loiChao = "Chào buổi chiều bé yêu~ ";

        } else {
            loiChao = "Chào buổi tối cục cưng~ ";
        }

        tvGreeting.setText(loiChao + tenNguoiDung + "!");
    }

    private void xuLyGiaoDienKhach(View view) {

        Button btnGuestLogin = view.findViewById(R.id.btnGuestLogin);

        if (btnGuestLogin != null) {

            btnGuestLogin.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent();
                    intent.setClassName(
                            requireContext(),
                            "com.example.doanltdd_flynn.LoginActivity"
                    );
                    startActivity(intent);

                } catch (Exception e) {
                    hienThongBao("Đang tải...");
                }
            });
        }
    }

    private void xuLyGiaoDienNguoiDung(View view) {

        tvStreak = view.findViewById(R.id.tvStreak);
        tvRecord = view.findViewById(R.id.tvRecord);
        llMyPlants = view.findViewById(R.id.llMyPlants);
        tvNoPlants = view.findViewById(R.id.tvNoPlants);

        tvDays = new TextView[]{
                view.findViewById(R.id.tvDay0),
                view.findViewById(R.id.tvDay1),
                view.findViewById(R.id.tvDay2),
                view.findViewById(R.id.tvDay3),
                view.findViewById(R.id.tvDay4),
                view.findViewById(R.id.tvDay5),
                view.findViewById(R.id.tvDay6)
        };

        Button btnDiary = view.findViewById(R.id.btnDiary);
        TextView tvSeeAll = view.findViewById(R.id.tvSeeAll);

        if (btnDiary != null) {
            btnDiary.setOnClickListener(v -> moGhiNhatKy());
        }

        if (tvSeeAll != null) {
            tvSeeAll.setOnClickListener(v -> chuyenTab(R.id.nav_my_plants));
        }

        // Bấm avatar -> sang tab Cá nhân
        View tvAvatar = view.findViewById(R.id.tvAvatar);

        if (tvAvatar != null) {
            tvAvatar.setOnClickListener(v -> chuyenTab(R.id.nav_profile));
        }
    }

    private void taiDuLieuTrangChu() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) return;

        final String userId = user.getUid();

        myPlantController.getMyPlants(
                userId,
                plants -> myPlantController.getMaxStreakRecord(
                        userId,
                        record -> {
                            if (!isAdded()) return;
                            hienThiDuLieu(plants, record);
                        },
                        this::baoLoiTaiDuLieu
                ),
                this::baoLoiTaiDuLieu
        );
    }

    private void hienThiDuLieu(List<MyPlant> plants, int record) {

        danhSachCay.clear();
        danhSachCay.addAll(plants);

        hienThiChuoi(plants, record);
        hienThiTuanChamSoc(plants);
        hienThiDanhSachCay(plants);
    }
    private void hienThiChuoi(List<MyPlant> plants, int record) {

        StreakSummary s = ChuoiUtil.summarize(plants, record);

        if (tvStreak != null) {
            tvStreak.setText(String.valueOf(s.getHighestCurrentStreak()));
        }

        if (tvRecord != null) {
            tvRecord.setText("Chuỗi dài nhất: " + s.getMaxStreakRecord() + " ngày");
        }
    }
    private void hienThiTuanChamSoc(List<MyPlant> plants) {

        if (tvDays == null) return;

        LocalDate thuHai = ChuoiUtil.todayDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        for (int i = 0; i < tvDays.length; i++) {

            TextView ngay = tvDays[i];

            if (ngay == null) continue;

            String key = thuHai.plusDays(i).toString(); // yyyy-MM-dd

            boolean daCham = false;

            for (MyPlant plant : plants) {
                if (plant.getCareDays() != null && plant.getCareDays().contains(key)) {
                    daCham = true;
                    break;
                }
            }

            ngay.setBackgroundResource(
                    daCham ? R.drawable.bg_home_day_active : R.drawable.bg_home_day_inactive
            );
            ngay.setTextColor(daCham ? 0xFFFFFFFF : 0xFF68766D);
            ngay.setTypeface(null, daCham
                    ? android.graphics.Typeface.BOLD
                    : android.graphics.Typeface.NORMAL);
        }
    }
    private void hienThiDanhSachCay(List<MyPlant> plants) {

        if (llMyPlants == null) return;

        llMyPlants.removeAllViews();

        boolean trong = plants.isEmpty();

        if (tvNoPlants != null) {
            tvNoPlants.setVisibility(trong ? View.VISIBLE : View.GONE);
        }

        // Chỉ hiện tối đa 8 cây ở Trang chủ, còn lại bấm "Xem tất cả"
        int soCayHienThi = Math.min(plants.size(), 8);

        LayoutInflater inflater = LayoutInflater.from(requireContext());

        String homNay = ChuoiUtil.todayDate().toString();

        for (int i = 0; i < soCayHienThi; i++) {

            MyPlant plant = plants.get(i);

            View card = inflater.inflate(R.layout.home_item_my_plant, llMyPlants, false);

            TextView tvName = card.findViewById(R.id.tvPlantName);
            TextView tvStatus = card.findViewById(R.id.tvPlantStatus);
            ImageView img = card.findViewById(R.id.imgPlant);

            // Ưu tiên biệt danh
            String ten = plant.getNickname() != null && !plant.getNickname().trim().isEmpty()
                    ? plant.getNickname().trim()
                    : plant.getPlantName();

            tvName.setText(ten);

            List<String> ngayCham = plant.getCareDays();

            if (ngayCham == null || ngayCham.isEmpty()) {
                tvStatus.setText("Chưa có chuỗi");
            } else if (ngayCham.contains(homNay)) {
                tvStatus.setText("Đã chăm hôm nay");
            } else {
                tvStatus.setText("Chờ chăm sóc");
            }
            img.setContentDescription(ten);

            final String plantId = plant.getMyPlantId();

            card.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), MyPlantDetailActivity.class);
                intent.putExtra(MyPlantDetailActivity.EXTRA_PLANT_ID, plantId);
                startActivity(intent);
            });

            llMyPlants.addView(card);
        }
    }

    private void moGhiNhatKy() {

        if (danhSachCay.isEmpty()) {
            hienThongBao("Em chưa có cây nào. Muốn chăm thêm bé cây hông!");
            chuyenTab(R.id.nav_my_plants);
            return;
        }

        if (danhSachCay.size() == 1) {
            moManHinhGhiNhatKy(danhSachCay.get(0));
            return;
        }
        String[] tenCay = new String[danhSachCay.size()];

        for (int i = 0; i < danhSachCay.size(); i++) {

            MyPlant plant = danhSachCay.get(i);

            tenCay[i] = plant.getNickname() != null && !plant.getNickname().trim().isEmpty()
                    ? plant.getNickname().trim()
                    : plant.getPlantName();
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Ghi nhật ký cho cây zạ em?")
                .setItems(tenCay, (dialog, which) -> moManHinhGhiNhatKy(danhSachCay.get(which)))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void moManHinhGhiNhatKy(MyPlant plant) {
        Intent intent = new Intent(requireContext(), AddCareLogActivity.class);
        intent.putExtra(AddCareLogActivity.EXTRA_PLANT_ID, plant.getMyPlantId());
        startActivity(intent);
    }

    private void xuLyTimKiem(EditText edtSearch) {

        if (edtSearch == null) return;

        edtSearch.setOnEditorActionListener((textView, actionId, event) -> {

            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE) {

                String tuKhoa = edtSearch.getText().toString().trim();

                if (tuKhoa.isEmpty()) {
                    hienThongBao("Vui lòng nhập nội dung cần tìm.");
                    return true;
                }
                hienThongBao("Từ khóa tìm kiếm: " + tuKhoa);

                return true;
            }

            return false;
        });
    }

    private void xuLyKhuVucKhamPha(View view) {
        ganSuKien(view, R.id.tvSeeEncyclopedia, () -> chuyenTab(R.id.nav_encyclopedia));

        ganSuKienTODO(view, R.id.cardLeafyVegetables, "Rau ăn lá");
        ganSuKienTODO(view, R.id.cardFruitTrees, "Cây ăn quả");
        ganSuKienTODO(view, R.id.cardFlowers, "Hoa");
        ganSuKienTODO(view, R.id.cardMedicinalPlants, "Dược liệu");

        ganSuKienTODO(view, R.id.tvSeeKnowledge, "Danh sách Kiến thức hữu ích");

        ganSuKienTODO(view, R.id.cardKnowledgeOne, "Bài: Cách nhận biết cây thiếu nước");
        ganSuKienTODO(view, R.id.cardKnowledgeTwo, "Bài: Phòng sâu bệnh cho lá cây");

        ganSuKien(view, R.id.tvSeeCommunity, () -> chuyenTab(R.id.nav_community));

        ganSuKienTODO(view, R.id.cardCommunityPost, "Chi tiết bài đăng cộng đồng");
    }

    private void chuyenTab(int menuId) {

        if (getActivity() == null) return;

        com.google.android.material.bottomnavigation.BottomNavigationView nav =
                requireActivity().findViewById(R.id.bottom_nav);

        if (nav != null) {
            nav.setSelectedItemId(menuId);
        } else if (getActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).openFragment(menuId);
        }
    }

    private void ganSuKien(View root, int viewId, Runnable hanhDong) {

        View item = root.findViewById(viewId);

        if (item != null) {
            item.setOnClickListener(v -> hanhDong.run());
        }
    }

    private void ganSuKienTODO(View root, int viewId, String tenManHinh) {

        View item = root.findViewById(viewId);

        if (item != null) {
            item.setOnClickListener(v ->
                    hienThongBao(tenManHinh + " sẽ được kết nối sau."));
        }
    }

    private void baoLoiTaiDuLieu(Exception e) {

        if (!isAdded()) return;

        hienThongBao("Không tải được dữ liệu: " + e.getMessage());
    }

    private void hienThongBao(String noiDung) {

        if (isAdded()) {
            Toast.makeText(
                    requireContext(),
                    noiDung,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
