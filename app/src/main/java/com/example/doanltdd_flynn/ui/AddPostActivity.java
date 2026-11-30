package com.example.doanltdd_flynn.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.doanltdd_flynn.R;
import com.example.doanltdd_flynn.controller.PostController;
import com.example.doanltdd_flynn.modell.PlantSuggestion;
import com.example.doanltdd_flynn.modell.Post;
import com.example.doanltdd_flynn.modell.PostCategory;
import com.example.doanltdd_flynn.utils.ImageUtil;
import com.example.doanltdd_flynn.utils.UiUtil;
import com.example.doanltdd_flynn.utils.UserUtil;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddPostActivity extends AppCompatActivity {

    public static final String EXTRA_POST_ID = "post_id";   // có = chế độ sửa bài
    private static final int MAX_CHIPS = 30;

    private PostController postController;
    private FirebaseUser user;
    private String editPostId;
    private Post editingPost;

    private MaterialAutoCompleteTextView actCategory;
    private TextInputEditText etContent;
    private ChipGroup chipHashtags;
    private MaterialButton btnSave, btnPickImage, btnRemoveImage;
    private View cardPreview;
    private ImageView imgPreview;

    private List<PlantSuggestion> suggestions = new ArrayList<>();
    private boolean suggestionsLoaded = false;

    // Ảnh: newImageBytes != null = có ảnh mới chọn; imageRemoved = người dùng bỏ ảnh cũ
    private byte[] newImageBytes = null;
    private boolean imageRemoved = false;
    private String oldImageUrl = null;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Bộ chọn ảnh hệ thống (Photo Picker, không cần xin quyền)
    private final androidx.activity.result.ActivityResultLauncher<PickVisualMediaRequest> pickImage =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onImagePicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_post);
        UiUtil.applyEdgeToEdge(this, findViewById(R.id.root));

        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Đăng nhập để đăng bài", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        postController = new PostController();
        editPostId = getIntent().getStringExtra(EXTRA_POST_ID);
        boolean editing = editPostId != null;

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(editing ? "Sửa bài viết" : "Đăng bài viết");
        toolbar.setNavigationOnClickListener(v -> finish());

        actCategory = findViewById(R.id.actCategory);
        etContent = findViewById(R.id.etContent);
        chipHashtags = findViewById(R.id.chipHashtags);
        btnSave = findViewById(R.id.btnSave);
        btnPickImage = findViewById(R.id.btnPickImage);
        btnRemoveImage = findViewById(R.id.btnRemoveImage);
        cardPreview = findViewById(R.id.cardPreview);
        imgPreview = findViewById(R.id.imgPreview);

        actCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1,
                PostCategory.labels()));
        actCategory.setText(PostCategory.SHARE.getLabel(), false);

        btnSave.setText(editing ? "Lưu thay đổi" : "Đăng bài");
        btnSave.setOnClickListener(v -> save());

        btnPickImage.setOnClickListener(v -> pickImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        btnRemoveImage.setOnClickListener(v -> {
            newImageBytes = null;
            imageRemoved = true;
            showPreview();
        });

        loadSuggestions();
        if (editing) loadEditingPost();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // ===== Ảnh =====

    private void onImagePicked(Uri uri) {
        if (uri == null) return;   // người dùng đóng bộ chọn
        btnPickImage.setEnabled(false);
        executor.execute(() -> {
            try {
                byte[] bytes = ImageUtil.compress(this, uri);
                runOnUiThread(() -> {
                    btnPickImage.setEnabled(true);
                    newImageBytes = bytes;
                    imageRemoved = false;
                    showPreview();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    btnPickImage.setEnabled(true);
                    Toast.makeText(this, "Không đọc được ảnh: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    // Hiển thị ảnh mới chọn, hoặc ảnh cũ của bài (khi sửa), hoặc ẩn đi
    private void showPreview() {
        boolean hasOld = oldImageUrl != null && !oldImageUrl.isEmpty() && !imageRemoved;

        if (newImageBytes != null) {
            cardPreview.setVisibility(View.VISIBLE);
            Glide.with(this).load(newImageBytes).centerCrop().into(imgPreview);
        } else if (hasOld) {
            cardPreview.setVisibility(View.VISIBLE);
            Glide.with(this).load(oldImageUrl).centerCrop().into(imgPreview);
        } else {
            cardPreview.setVisibility(View.GONE);
        }

        boolean hasImage = newImageBytes != null || hasOld;
        btnRemoveImage.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        btnPickImage.setText(hasImage ? "Đổi ảnh" : "Thêm ảnh");
    }

    // ===== Hashtag =====

    private void loadSuggestions() {
        postController.getPlantSuggestions(list -> {
            if (isFinishing()) return;
            suggestions = list;
            suggestionsLoaded = true;

            chipHashtags.removeAllViews();
            int count = 0;
            for (PlantSuggestion p : suggestions) {
                if (count++ >= MAX_CHIPS) break;
                Chip chip = (Chip) LayoutInflater.from(this)
                        .inflate(R.layout.chip_hashtag, chipHashtags, false);
                chip.setText(p.getName());
                chip.setOnCheckedChangeListener((button, checked) -> {
                    if (checked && countChecked() > PostController.MAX_HASHTAGS) {
                        button.setChecked(false);
                        Toast.makeText(this, "Chỉ gắn tối đa " + PostController.MAX_HASHTAGS
                                + " cây", Toast.LENGTH_SHORT).show();
                    }
                });
                chipHashtags.addView(chip);
            }
            applyEditingSelection();
        }, e -> findViewById(R.id.tvHashtagLabel).setVisibility(View.GONE));
    }

    private void loadEditingPost() {
        postController.getPost(editPostId, post -> {
            if (isFinishing()) return;
            if (post == null || !user.getUid().equals(post.getAuthorId())) {
                Toast.makeText(this, "Không tìm thấy bài viết", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            editingPost = post;
            oldImageUrl = post.getImageUrl();
            etContent.setText(post.getContent());
            PostCategory c = post.getCategory() == null ? PostCategory.SHARE : post.getCategory();
            actCategory.setText(c.getLabel(), false);
            showPreview();
            applyEditingSelection();
        }, e -> {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void applyEditingSelection() {
        if (editingPost == null || !suggestionsLoaded) return;
        for (int i = 0; i < chipHashtags.getChildCount(); i++) {
            Chip chip = (Chip) chipHashtags.getChildAt(i);
            chip.setChecked(editingPost.getHashtags().contains(chip.getText().toString()));
        }
    }

    private int countChecked() {
        int n = 0;
        for (int i = 0; i < chipHashtags.getChildCount(); i++) {
            if (((Chip) chipHashtags.getChildAt(i)).isChecked()) n++;
        }
        return n;
    }

    // ===== Lưu =====

    private void save() {
        String content = etContent.getText() == null ? "" : etContent.getText().toString();
        PostCategory category = PostCategory.fromLabel(
                actCategory.getText() == null ? "" : actCategory.getText().toString());

        List<String> tags = new ArrayList<>();
        List<String> plantIds = new ArrayList<>();
        for (int i = 0; i < chipHashtags.getChildCount(); i++) {
            Chip chip = (Chip) chipHashtags.getChildAt(i);
            if (!chip.isChecked()) continue;
            String name = chip.getText().toString();
            tags.add(name);
            for (PlantSuggestion p : suggestions) {
                if (name.equals(p.getName()) && p.getPlantId() != null) {
                    plantIds.add(p.getPlantId());
                    break;
                }
            }
        }

        boolean editing = editPostId != null;
        if (editing && editingPost == null) return;   // bài cũ chưa tải xong

        Post post = editing ? editingPost : new Post();
        post.setContent(content);
        post.setCategory(category);
        post.setHashtags(tags);
        post.setPlantIds(plantIds);
        if (editing) {
            if (imageRemoved && newImageBytes == null) post.setImageUrl(null);
        } else {
            post.setAuthorId(user.getUid());
            post.setAuthorName(UserUtil.displayName(user));
        }

        setSaving(true);
        if (editing) {
            postController.updatePost(post, newImageBytes, unused -> {
                // Ảnh cũ không còn dùng (đã đổi hoặc đã bỏ) thì xóa khỏi Storage
                if (newImageBytes != null || imageRemoved) postController.deleteImage(oldImageUrl);
                onSaved("Đã cập nhật bài viết");
            }, this::onFailed);
        } else {
            postController.createPost(post, newImageBytes, unused -> onSaved("Đã đăng bài viết"),
                    this::onFailed);
        }
    }

    private void setSaving(boolean saving) {
        btnSave.setEnabled(!saving);
        btnPickImage.setEnabled(!saving);
        if (saving && newImageBytes != null) btnSave.setText("Đang tải ảnh lên...");
    }

    private void onSaved(String message) {
        setSaving(false);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void onFailed(Exception e) {
        setSaving(false);
        btnSave.setText(editPostId != null ? "Lưu thay đổi" : "Đăng bài");
        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
    }
}
