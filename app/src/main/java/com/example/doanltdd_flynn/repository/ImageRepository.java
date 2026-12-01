package com.example.doanltdd_flynn.repository;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import android.util.Base64;

import java.util.UUID;

public class ImageRepository {

    private final FirebaseStorage storage;

    public ImageRepository() {
        storage = FirebaseStorage.getInstance();
    }

    // Ảnh lưu trong tài liệu Firestore (data URI) khi không dùng được Storage. Giới hạn ~1 MiB/tài liệu.
    private static final int MAX_INLINE_BYTES = 700 * 1024;

    // Tải ảnh (JPEG đã nén) lên Storage, trả về đường dẫn tải về.
    // Nếu Storage lỗi / chưa bật / luật chặn / quá thời gian thì tự lưu ảnh ngay trong bài viết (data URI).
    public void upload(String userId, byte[] jpegBytes,
                       OnSuccessListener<String> successListener,
                       OnFailureListener failureListener) {

        storage.setMaxUploadRetryTimeMillis(10_000);
        storage.setMaxOperationRetryTimeMillis(10_000);

        StorageReference ref = storage.getReference()
                .child("bai_viet")
                .child(userId)
                .child(UUID.randomUUID() + ".jpg");

        ref.putBytes(jpegBytes)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    return ref.getDownloadUrl();
                })
                .addOnSuccessListener(uri -> successListener.onSuccess(uri.toString()))
                .addOnFailureListener(e -> {
                    if (jpegBytes.length > MAX_INLINE_BYTES) {
                        failureListener.onFailure(new Exception(
                                "Không tải ảnh lên được (" + e.getMessage()
                                        + "). Ảnh quá lớn, hãy chọn ảnh nhỏ hơn."));
                        return;
                    }
                    successListener.onSuccess("data:image/jpeg;base64,"
                            + Base64.encodeToString(jpegBytes, Base64.NO_WRAP));
                });
    }

    // Xóa ảnh cũ theo đường dẫn, lỗi thì bỏ qua (không ảnh hưởng bài viết)
    public void deleteByUrl(String url) {
        if (url == null || url.trim().isEmpty() || url.startsWith("data:")) return;
        try {
            storage.getReferenceFromUrl(url).delete();
        } catch (Exception ignored) {
        }
    }
}
