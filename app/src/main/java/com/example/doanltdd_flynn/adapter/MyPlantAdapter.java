package com.example.doanltdd_flynn.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.modell.MyPlant;
import com.example.doanltdd_flynn.utils.ChuoiUtil;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MyPlantAdapter
        extends RecyclerView.Adapter<MyPlantAdapter.MyPlantViewHolder> {

    public interface Listener {
        void onItemClick(MyPlant plant);
        void onQuickCareClick(MyPlant plant);
    }

    private final List<MyPlant> plantList = new ArrayList<>();
    private final Listener listener;

    public MyPlantAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<MyPlant> plants) {
        plantList.clear();

        if (plants != null) {
            plantList.addAll(plants);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MyPlantViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_plant, parent, false);

        return new MyPlantViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull MyPlantViewHolder holder, int position) {

        Context context = holder.itemView.getContext();
        MyPlant plant = plantList.get(position);

        // Hiển thị ảnh cây
        Glide.with(holder.itemView)
                .load(plant.getImageUrl())
                .placeholder(R.drawable.ic_plant)
                .error(R.drawable.ic_plant)
                .centerCrop()
                .into(holder.imgPlant);

        // Tên cây
        String plantName = plant.getPlantName();
        if (plantName == null || plantName.trim().isEmpty()) {
            plantName = "Cây chưa có tên";
        }
        holder.tvName.setText(plantName);

        //  Tuổi cây
        int companionDays = ChuoiUtil.calculateCompanionDays(plant.getPlantingDate());
        holder.tvStreak.setText("Ngày thứ " + Math.max(companionDays, 1));

        List<String> careDays = plant.getCareDays();
        int currentStreak = ChuoiUtil.calculateCurrentStreak(careDays);
        holder.tvStreakPill.setText("Chuỗi: " + currentStreak + " ngày");

        // Trạng thái phát triển
        String rawStatus = plant.getStatus() == null
                ? ""
                : plant.getStatus().trim().toUpperCase(Locale.ROOT);

        boolean isHarvested = "DA_THU_HOACH".equals(rawStatus);

        holder.tvStatus.setText(getPlantStatusText(rawStatus));
        holder.progressPlant.setProgress(getPlantProgress(rawStatus));

        if (isHarvested) {
            holder.tvStatus.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.flynn_orange_light))
            );
            holder.tvStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.flynn_orange)
            );
        } else {
            holder.tvStatus.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.flynn_green_light))
            );
            holder.tvStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.flynn_green_dark)
            );
        }

        // Đổ màu 7 ô vuông
        Set<String> careSet = new HashSet<>();
        if (careDays != null) {
            careSet.addAll(careDays);
        }

        LocalDate today = ChuoiUtil.todayDate();
        int greenColor = ContextCompat.getColor(context, R.color.flynn_green);
        int emptyColor = ContextCompat.getColor(context, R.color.flynn_grey_light);

        for (int i = 0; i < holder.dayBoxes.length; i++) {
            LocalDate date = today.minusDays(6 - i);
            boolean cared = careSet.contains(ChuoiUtil.toKey(date));
            holder.dayBoxes[i].setCardBackgroundColor(cared ? greenColor : emptyColor);
        }

        // Kiểm tra hôm nay đã có nhật ký chăm sóc chưa
        String stateName = String.valueOf(ChuoiUtil.getStreakState(careDays));
        boolean caredToday = "CARED_TODAY".equals(stateName);

        // Cập nhật nút chăm sóc
        if (isHarvested) {
            holder.btnQuickCare.setText("Đã thu hoạch");
        } else if (caredToday) {
            holder.btnQuickCare.setText("✓ Đã chăm sóc");
        } else {
            holder.btnQuickCare.setText("Chăm nhanh");
        }

        boolean canQuickCare = !isHarvested && !caredToday;
        holder.btnQuickCare.setEnabled(canQuickCare);
        holder.btnQuickCare.setAlpha(canQuickCare ? 1.0f : 0.7f);

        // Nhấn thẻ cây để xem chi tiết
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(plant);
            }
        });

        // Nhấn nút chăm nhanh
        holder.btnQuickCare.setOnClickListener(v -> {
            if (listener != null && canQuickCare) {
                listener.onQuickCareClick(plant);
            }
        });
    }

    private String getPlantStatusText(String value) {
        switch (value) {
            case "GIEO_HAT":
                return "Gieo hạt";
            case "NAY_MAM":
                return "Nảy mầm";
            case "TRUONG_THANH":
                return "Ra hoa";
            case "DA_THU_HOACH":
                return "Thu hoạch";
            case "DANG_TRONG":
            case "DANG_PHAT_TRIEN":
            default:
                return "Phát triển";
        }
    }

    private int getPlantProgress(String value) {
        switch (value) {
            case "GIEO_HAT":
                return 20;
            case "NAY_MAM":
                return 40;
            case "TRUONG_THANH":
                return 80;
            case "DA_THU_HOACH":
                return 95;
            case "DANG_TRONG":
            case "DANG_PHAT_TRIEN":
            default:
                return 60;
        }
    }

    @Override
    public int getItemCount() {
        return plantList.size();
    }

    static class MyPlantViewHolder extends RecyclerView.ViewHolder {

        ImageView imgPlant;
        TextView tvName;
        TextView tvStatus;
        TextView tvStreak;
        TextView tvStreakPill;
        LinearProgressIndicator progressPlant;
        MaterialButton btnQuickCare;
        MaterialCardView[] dayBoxes;

        public MyPlantViewHolder(@NonNull View itemView) {
            super(itemView);

            imgPlant = itemView.findViewById(R.id.imgPlant);
            tvName = itemView.findViewById(R.id.tvName);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvStreak = itemView.findViewById(R.id.tvStreak);
            tvStreakPill = itemView.findViewById(R.id.tvStreakPill);
            progressPlant = itemView.findViewById(R.id.progressPlant);
            btnQuickCare = itemView.findViewById(R.id.btnQuickCare);

            dayBoxes = new MaterialCardView[]{
                    itemView.findViewById(R.id.day1),
                    itemView.findViewById(R.id.day2),
                    itemView.findViewById(R.id.day3),
                    itemView.findViewById(R.id.day4),
                    itemView.findViewById(R.id.day5),
                    itemView.findViewById(R.id.day6),
                    itemView.findViewById(R.id.day7)
            };
        }
    }
}
