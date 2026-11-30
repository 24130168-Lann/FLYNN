package com.example.doanltdd_flynn.repository;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.UUID;

public class ImageRepository {

    private final FirebaseStorage storage;

    public ImageRepository() {
        storage = FirebaseStorage.getInstance();
    }

    // Tải ảnh (JPEG đã nén) lên Storage, trả về đường dẫn tải về
    public void upload(String userId, byte[] jpegBytes,
                       OnSuccessListener<String> successListener,
                       OnFailureListener failureListener) {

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
                .addOnFailureListener(failureListener);
    }

    // Xóa ảnh cũ theo đường dẫn, lỗi thì bỏ qua (không ảnh hưởng bài viết)
    public void deleteByUrl(String url) {
        if (url == null || url.trim().isEmpty()) return;
        try {
            storage.getReferenceFromUrl(url).delete();
        } catch (Exception ignored) {
        }
    }
}
