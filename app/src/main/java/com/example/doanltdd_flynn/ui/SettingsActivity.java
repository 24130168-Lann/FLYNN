package com.example.trangcanhan;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_settings);
        SharedPreferences sp = AppPrefs.get(this);
        EditText etName = findViewById(R.id.etName);
        SwitchMaterial swDark = findViewById(R.id.swDark);
        etName.setText(sp.getString(AppPrefs.NAME, "Khóm Ú"));
        swDark.setChecked(sp.getBoolean(AppPrefs.DARK, false));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSaveName).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) { etName.setError("Tên không được để trống"); return; }
            sp.edit().putString(AppPrefs.NAME, name).apply();
            Toast.makeText(this, "Đã lưu tên", Toast.LENGTH_SHORT).show();
        });
        swDark.setOnCheckedChangeListener((v, on) -> {
            sp.edit().putBoolean(AppPrefs.DARK, on).apply();
            AppCompatDelegate.setDefaultNightMode(on ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }
}
