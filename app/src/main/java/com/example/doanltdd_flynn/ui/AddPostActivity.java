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
    // Trạng thái xử lý để tránh thao tác đồng thời
    private boolean isProcessingImage = false;
    private boolean isSaving = false;
    private boolean isLoadingPost = false;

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

        if (user == null || user.isAnonymous()) {

            Toast.makeText(
                    this,
                    "Vui lòng đăng nhập bằng tài khoản thành viên để đăng bài.",
                    Toast.LENGTH_LONG
            ).show();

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




    private void onImagePicked(Uri uri) {

        if (uri == null || !isScreenActive()) {
            return;
        }

        if (isSaving || isProcessingImage) {
            return;
        }

        isProcessingImage = true;
        updateActionButtons();

        // Dùng Application Context để tránh giữ Activity
        // trong thời gian xử lý ảnh ở luồng nền.
        android.content.Context appContext = getApplicationContext();

        executor.execute(() -> {

            try {

                byte[] bytes = ImageUtil.compress(appContext, uri);

                if (bytes == null || bytes.length == 0) {
                    throw new java.io.IOException(
                            "Ảnh không hợp lệ hoặc không thể nén."
                    );
                }

                runOnUiThread(() -> {

                    if (!isScreenActive()) {
                        return;
                    }

                    isProcessingImage = false;

                    newImageBytes = bytes;
                    imageRemoved = false;

                    showPreview();
                    updateActionButtons();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (!isScreenActive()) {
                        return;
                    }

                    isProcessingImage = false;
                    updateActionButtons();

                    Toast.makeText(
                            this,
                            "Không đọc được ảnh: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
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




    private void loadSuggestions() {

        postController.getPlantSuggestions(list -> {

            if (!isScreenActive()) {
                return;
            }

            suggestions = list == null
                    ? new ArrayList<>()
                    : list;

            suggestionsLoaded = true;
            chipHashtags.removeAllViews();

            int count = 0;

            for (PlantSuggestion p : suggestions) {

                if (p == null
                        || p.getName() == null
                        || p.getName().trim().isEmpty()
                        || p.getPlantId() == null
                        || p.getPlantId().trim().isEmpty()) {
                    continue;
                }

                if (count >= MAX_CHIPS) {
                    break;
                }

                count++;

                Chip chip = (Chip) LayoutInflater.from(this)
                        .inflate(
                                R.layout.chip_hashtag,
                                chipHashtags,
                                false
                        );

                chip.setText(p.getName().trim());

                // Giữ đúng ID của cây tương ứng với Chip
                chip.setTag(p);

                chip.setOnCheckedChangeListener((button, checked) -> {

                    if (checked
                            && countChecked() > PostController.MAX_HASHTAGS) {

                        button.setChecked(false);

                        Toast.makeText(
                                this,
                                "Chỉ gắn tối đa "
                                        + PostController.MAX_HASHTAGS
                                        + " cây",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });

                chipHashtags.addView(chip);
            }

            applyEditingSelection();

        }, e -> {

            if (!isScreenActive()) {
                return;
            }

            View label = findViewById(R.id.tvHashtagLabel);

            if (label != null) {
                label.setVisibility(View.GONE);
            }
        });
    }



    private void loadEditingPost() {

        isLoadingPost = true;
        updateActionButtons();

        postController.getPost(
                editPostId,

                post -> {

                    if (!isScreenActive()) {
                        return;
                    }

                    isLoadingPost = false;

                    if (post == null
                            || !user.getUid().equals(post.getAuthorId())) {

                        updateActionButtons();

                        Toast.makeText(
                                this,
                                "Không tìm thấy bài viết hoặc bạn không có quyền chỉnh sửa.",
                                Toast.LENGTH_LONG
                        ).show();

                        finish();
                        return;
                    }

                    editingPost = post;

                    oldImageUrl = post.getImageUrl();

                    etContent.setText(post.getContent());

                    PostCategory category = post.getCategory() == null
                            ? PostCategory.SHARE
                            : post.getCategory();

                    actCategory.setText(category.getLabel(), false);

                    showPreview();
                    applyEditingSelection();
                    updateActionButtons();
                },

                error -> {

                    if (!isScreenActive()) {
                        return;
                    }

                    isLoadingPost = false;
                    updateActionButtons();

                    Toast.makeText(
                            this,
                            "Không tải được bài viết: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                }
        );
    }


    private int countChecked() {
        int n = 0;
        for (int i = 0; i < chipHashtags.getChildCount(); i++) {
            if (((Chip) chipHashtags.getChildAt(i)).isChecked()) n++;
        }
        return n;
    }


    /**
     * Khôi phục các cây đã được gắn vào bài viết khi mở chế độ chỉnh sửa.
     * Ưu tiên đối chiếu bằng plantId; nếu bài viết cũ chưa có plantIds
     * thì đối chiếu bằng tên cây trong hashtags.
     */
    private void applyEditingSelection() {

        if (editingPost == null || chipHashtags == null) {
            return;
        }

        List<String> savedPlantIds = editingPost.getPlantIds();
        List<String> savedHashtags = editingPost.getHashtags();

        if (savedPlantIds == null) {
            savedPlantIds = new ArrayList<>();
        }

        if (savedHashtags == null) {
            savedHashtags = new ArrayList<>();
        }

        // Kiểm tra bài viết có ID cây hợp lệ hay không.
        boolean hasSavedPlantIds = false;

        for (String id : savedPlantIds) {
            if (id != null && !id.trim().isEmpty()) {
                hasSavedPlantIds = true;
                break;
            }
        }

        // Xóa lựa chọn cũ trước khi khôi phục để tránh chọn trùng
        // nếu phương thức được gọi lại.
        for (int i = 0; i < chipHashtags.getChildCount(); i++) {

            View child = chipHashtags.getChildAt(i);

            if (child instanceof Chip) {
                ((Chip) child).setChecked(false);
            }
        }

        int selectedCount = 0;

        for (int i = 0; i < chipHashtags.getChildCount(); i++) {

            View child = chipHashtags.getChildAt(i);

            if (!(child instanceof Chip)) {
                continue;
            }

            Chip chip = (Chip) child;

            Object tag = chip.getTag();

            if (!(tag instanceof PlantSuggestion)) {
                continue;
            }

            PlantSuggestion suggestion = (PlantSuggestion) tag;

            boolean shouldSelect = false;

            if (hasSavedPlantIds) {

                // Ưu tiên đối chiếu bằng ID cây.
                String currentPlantId = suggestion.getPlantId();

                if (currentPlantId != null) {

                    for (String savedId : savedPlantIds) {

                        if (savedId != null
                                && currentPlantId.trim().equals(savedId.trim())) {

                            shouldSelect = true;
                            break;
                        }
                    }
                }

            } else {

                // Tương thích với bài viết cũ chỉ lưu tên cây.
                String currentName = suggestion.getName();

                if (currentName != null) {

                    for (String savedName : savedHashtags) {

                        if (savedName != null
                                && currentName.trim().equalsIgnoreCase(
                                savedName.trim())) {

                            shouldSelect = true;
                            break;
                        }
                    }
                }
            }

            // Chỉ khôi phục tối đa số cây được phép gắn.
            if (shouldSelect
                    && selectedCount < PostController.MAX_HASHTAGS) {

                chip.setChecked(true);
                selectedCount++;
            }
        }
    }


    private void save() {
        // Không cho lưu nhiều lần hoặc lưu khi đang tải bài cũ
        if (isSaving || isLoadingPost) {
            return;
        }

// Không cho lưu khi ảnh vẫn đang được xử lý
        if (isProcessingImage) {

            Toast.makeText(
                    this,
                    "Ảnh đang được xử lý, vui lòng đợi hoàn tất.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

// Kiểm tra lại tài khoản hiện tại
        FirebaseUser currentUser = FirebaseAuth
                .getInstance()
                .getCurrentUser();

        if (currentUser == null
                || currentUser.isAnonymous()
                || !currentUser.getUid().equals(user.getUid())) {

            Toast.makeText(
                    this,
                    "Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }
        String content = etContent.getText() == null ? "" : etContent.getText().toString();
        PostCategory category = PostCategory.fromLabel(
                actCategory.getText() == null ? "" : actCategory.getText().toString());

        List<String> tags = new ArrayList<>();
        List<String> plantIds = new ArrayList<>();

        for (int i = 0; i < chipHashtags.getChildCount(); i++) {

            Chip chip = (Chip) chipHashtags.getChildAt(i);

            if (!chip.isChecked()) {
                continue;
            }

            Object tag = chip.getTag();

            if (!(tag instanceof PlantSuggestion)) {
                continue;
            }

            PlantSuggestion selected = (PlantSuggestion) tag;

            String name = selected.getName();
            String plantId = selected.getPlantId();

            if (name == null || name.trim().isEmpty()
                    || plantId == null || plantId.trim().isEmpty()) {
                continue;
            }

            // Hai danh sách luôn cùng thứ tự và số lượng
            tags.add(name.trim());
            plantIds.add(plantId.trim());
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

        isSaving = saving;
        updateActionButtons();
    }

    private void updateActionButtons() {

        boolean busy = isSaving
                || isProcessingImage
                || isLoadingPost;

        btnSave.setEnabled(!busy);
        btnPickImage.setEnabled(!busy);
        btnRemoveImage.setEnabled(!busy);

        if (isSaving) {

            btnSave.setText(
                    newImageBytes != null
                            ? "Đang tải ảnh lên..."
                            : "Đang lưu..."
            );

        } else {

            btnSave.setText(
                    editPostId != null
                            ? "Lưu thay đổi"
                            : "Đăng bài"
            );
        }
    }

    private boolean isScreenActive() {

        return !isFinishing() && !isDestroyed();
    }


    private void onSaved(String message) {

        if (!isScreenActive()) {
            return;
        }

        setSaving(false);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();

        finish();
    }

    private void onFailed(Exception e) {

        if (!isScreenActive()) {
            return;
        }

        setSaving(false);

        Toast.makeText(
                this,
                "Không thể lưu bài viết: " + e.getMessage(),
                Toast.LENGTH_LONG
        ).show();
    }


}

