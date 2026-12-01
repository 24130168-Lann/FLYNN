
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

    // Tải ảnh JPEG đã nén lên Firebase Storage.
    // Trả về download URL sau khi tải thành công.
    public void upload(
            String userId,
            byte[] jpegBytes,
            OnSuccessListener<String> successListener,
            OnFailureListener failureListener
    ) {

        if (userId == null || userId.trim().isEmpty()) {

            failureListener.onFailure(
                    new IllegalArgumentException("Thiếu UID người dùng")
            );

            return;
        }

        if (jpegBytes == null || jpegBytes.length == 0) {

            failureListener.onFailure(
                    new IllegalArgumentException("Dữ liệu ảnh rỗng")
            );

            return;
        }

        StorageReference ref = storage.getReference()
                .child("bai_viet")
                .child(userId)
                .child(UUID.randomUUID() + ".jpg");

        ref.putBytes(jpegBytes)

                .continueWithTask(task -> {

                    if (!task.isSuccessful()) {

                        Exception error = task.getException();

                        if (error != null) {
                            throw error;
                        }

                        throw new IllegalStateException(
                                "Không thể tải ảnh lên Firebase Storage"
                        );
                    }

                    return ref.getDownloadUrl();
                })

                .addOnSuccessListener(uri -> {

                    if (uri == null) {

                        failureListener.onFailure(
                                new IllegalStateException(
                                        "Không lấy được đường dẫn ảnh"
                                )
                        );

                        return;
                    }

                    successListener.onSuccess(uri.toString());
                })

                .addOnFailureListener(failureListener);
    }

    // Xóa ảnh theo download URL.
    // Đây là thao tác bất đồng bộ và hiện không chặn nghiệp vụ chính.
    public void deleteByUrl(String url) {

        if (url == null || url.trim().isEmpty()) {
            return;
        }

        try {

            storage.getReferenceFromUrl(url)
                    .delete();

        } catch (Exception ignored) {
            // Không để lỗi xóa ảnh làm hỏng thao tác khác.
        }
    }
}
