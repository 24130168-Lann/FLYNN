package com.example.doanltdd_flynn.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.controller.MyPlantController;
import com.example.doanltdd_flynn.modell.MyPlant;
import com.example.doanltdd_flynn.modell.PlantSuggestion;
import com.example.doanltdd_flynn.repository.LocalTestStore;
import com.example.doanltdd_flynn.utils.ChuoiUtil;
import com.example.doanltdd_flynn.utils.TextUtil;
import com.example.doanltdd_flynn.utils.UiUtil;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AddMyPlantActivity extends AppCompatActivity {

    private MyPlantController myPlantController;

    private MaterialAutoCompleteTextView actSearch;
    private TextInputEditText etName;
    private TextInputEditText etDate;
    private TextInputEditText etNote;

    private ChipGroup chipStage;

    private MaterialButton btnSave;
    private MaterialButton btnChooseImage;

    private ShapeableImageView imgSelectedPlant;

    private List<PlantSuggestion> suggestions = new ArrayList<>();

    private String selectedPlantId = null;

    private Uri selectedImageUri = null;

    private LocalDate plantingDate = ChuoiUtil.todayDate();

    // Hiển thị ảnh demo có sẵn trong drawable
    private void chooseDemoImage() {

        selectedImageUri = Uri.parse(
                "android.resource://"
                        + getPackageName()
                        + "/"
                        + R.drawable.anh_test
        );

        Glide.with(this)
                .load(selectedImageUri)
                .placeholder(R.drawable.ic_plant)
                .error(R.drawable.ic_plant)
                .centerCrop()
                .into(imgSelectedPlant);

        Toast.makeText(
                this,
                "Đã chọn ảnh",
                Toast.LENGTH_SHORT
        ).show();
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_add_my_plant);

        UiUtil.applyEdgeToEdge(
                this,
                findViewById(R.id.root)
        );

        myPlantController = new MyPlantController();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        actSearch = findViewById(R.id.actSearch);
        etName = findViewById(R.id.actName);
        etDate = findViewById(R.id.etDate);
        etNote = findViewById(R.id.etNote);

        chipStage = findViewById(R.id.chipStage);

        btnSave = findViewById(R.id.btnSave);

        imgSelectedPlant = findViewById(R.id.imgSelectedPlant);
        btnChooseImage = findViewById(R.id.btnChooseImage);

        // Ban đầu chỉ hiển thị icon mặc định
        imgSelectedPlant.setImageResource(R.drawable.ic_plant);

        setupStageChipsStyle();

        actSearch.setThreshold(1);

        chipStage.check(R.id.chipGrowing);

        etDate.setText(
                ChuoiUtil.display(
                        ChuoiUtil.toKey(plantingDate)
                )
        );

        etDate.setOnClickListener(v ->
                UiUtil.pickDate(
                        this,
                        plantingDate,
                        date -> {
                            plantingDate = date;

                            etDate.setText(
                                    ChuoiUtil.display(
                                            ChuoiUtil.toKey(date)
                                    )
                            );
                        }
                )
        );

        // Bấm nút chọn ảnh sẽ hiển thị ảnh demo
        btnChooseImage.setOnClickListener(v -> {
            chooseDemoImage();
        });

        // Theo dõi tên cây người dùng nhập
        etName.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                selectedPlantId = findPlantId(s.toString());
            }
        });

        // Chọn cây từ danh sách Bách khoa
        actSearch.setOnItemClickListener((parent, view, position, id) -> {

            String selectedName =
                    (String) parent.getItemAtPosition(position);

            PlantSuggestion selectedPlant =
                    findSuggestion(selectedName);

            if (selectedPlant != null) {

                etName.setText(selectedPlant.getName());

                selectedPlantId = selectedPlant.getPlantId();

                etName.setError(null);
            }
        });

        btnSave.setOnClickListener(v -> save());

        loadSuggestions();
    }
    private void setupStageChipsStyle() {

        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };

        ColorStateList bgColors = new ColorStateList(states, new int[]{
                ContextCompat.getColor(this, R.color.flynn_green),
                ContextCompat.getColor(this, R.color.flynn_surface)
        });

        ColorStateList textColors = new ColorStateList(states, new int[]{
                ContextCompat.getColor(this, R.color.white),
                ContextCompat.getColor(this, R.color.flynn_text)
        });

        ColorStateList strokeColors = new ColorStateList(states, new int[]{
                ContextCompat.getColor(this, R.color.flynn_green),
                ContextCompat.getColor(this, R.color.flynn_input_stroke)
        });

        int[] chipIds = {
                R.id.chipSeed,
                R.id.chipSprout,
                R.id.chipGrowing
        };

        for (int id : chipIds) {

            Chip chip = findViewById(id);

            if (chip != null) {
                chip.setChipBackgroundColor(bgColors);
                chip.setTextColor(textColors);
                chip.setChipStrokeColor(strokeColors);
            }
        }
    }

    private void loadSuggestions() {

        myPlantController.getPlantSuggestions(

                list -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    suggestions = list;

                    List<String> names = new ArrayList<>();

                    for (PlantSuggestion plant : suggestions) {
                        names.add(plant.getName());
                    }

                    SuggestionAdapter adapter =
                            new SuggestionAdapter(this, names);

                    actSearch.setAdapter(adapter);
                },

                e -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    Toast.makeText(
                            this,
                            "Không thể tải danh sách cây từ Bách khoa",
                            Toast.LENGTH_LONG
                    ).show();
                }
        );
    }
    private PlantSuggestion findSuggestion(String name) {

        String key = TextUtil.normalize(name);

        if (key.isEmpty()) {
            return null;
        }

        for (PlantSuggestion plant : suggestions) {

            if (TextUtil.normalize(plant.getName()).equals(key)) {
                return plant;
            }
        }

        return null;
    }

    private String findPlantId(String typedName) {

        PlantSuggestion plant = findSuggestion(typedName);

        if (plant != null) {
            return plant.getPlantId();
        }

        return null;
    }

    private String getSelectedStage() {

        int selectedId = chipStage.getCheckedChipId();

        if (selectedId == R.id.chipSeed) {
            return "GIEO_HAT";
        }

        if (selectedId == R.id.chipSprout) {
            return "NAY_MAM";
        }

        if (selectedId == R.id.chipGrowing) {
            return "DANG_PHAT_TRIEN";
        }

        return "DANG_PHAT_TRIEN";
    }

    private void save() {

        String name = etName.getText() == null
                ? ""
                : etName.getText().toString().trim();

        String note = etNote.getText() == null
                ? ""
                : etNote.getText().toString();

        if (name.isEmpty()) {

            etName.setError("Vui lòng nhập tên cây");
            etName.requestFocus();

            return;
        }

        MyPlant plant = new MyPlant();

        // Giữ nguyên cơ chế kiểm thử hiện tại
        plant.setUserId(null);

        plant.setPlantName(name);

        plant.setPlantId(selectedPlantId);

        plant.setPlantingDate(
                ChuoiUtil.toKey(plantingDate)
        );

        plant.setNote(note.trim());

        plant.setStatus(getSelectedStage());

        // Chỉ lưu ảnh khi người dùng đã bấm chọn ảnh
        if (selectedImageUri != null) {
            plant.setImageUrl(selectedImageUri.toString());
        } else {
            plant.setImageUrl(null);
        }

        btnSave.setEnabled(false);

        try {

            LocalTestStore.addPlant(plant);

            Toast.makeText(
                    this,
                    "Đã thêm cây thành công!",
                    Toast.LENGTH_SHORT
            ).show();

            finish();

        } catch (Exception e) {

            btnSave.setEnabled(true);

            Toast.makeText(
                    this,
                    "Không thể thêm cây: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
    private static class SuggestionAdapter extends ArrayAdapter<String> {

        private final List<String> all;

        private final List<String> shown = new ArrayList<>();

        SuggestionAdapter(Context context, List<String> names) {

            super(
                    context,
                    android.R.layout.simple_dropdown_item_1line
            );

            this.all = new ArrayList<>(names);
        }

        @Override
        public int getCount() {
            return shown.size();
        }

        @Override
        public String getItem(int position) {
            return shown.get(position);
        }

        @NonNull
        @Override
        public Filter getFilter() {

            return new Filter() {

                @Override
                protected FilterResults performFiltering(CharSequence constraint) {

                    String keyword = TextUtil.normalize(
                            constraint == null
                                    ? ""
                                    : constraint.toString()
                    );

                    List<String> resultList = new ArrayList<>();

                    if (!keyword.isEmpty()) {

                        for (String name : all) {

                            if (TextUtil.normalize(name).contains(keyword)) {
                                resultList.add(name);
                            }
                        }
                    }

                    FilterResults results = new FilterResults();

                    results.values = resultList;
                    results.count = resultList.size();

                    return results;
                }

                @Override
                @SuppressWarnings("unchecked")
                protected void publishResults(
                        CharSequence constraint,
                        FilterResults results
                ) {

                    shown.clear();

                    if (results.values != null) {
                        shown.addAll((List<String>) results.values);
                    }

                    notifyDataSetChanged();
                }

                @Override
                public CharSequence convertResultToString(Object resultValue) {
                    return (String) resultValue;
                }
            };
        }
    }
}
