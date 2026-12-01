
package com.example.doanltdd_flynn.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class ImageUtil {

    private static final int MAX_SIZE = 1280;
    private static final int QUALITY = 80;

    private ImageUtil() {
    }

    // Mở InputStream và kiểm tra dữ liệu trả về.
    private static InputStream openStream(
            Context context,
            Uri uri
    ) throws IOException {

        InputStream input = context
                .getContentResolver()
                .openInputStream(uri);

        if (input == null) {
            throw new IOException("Không thể mở ảnh đã chọn");
        }

        return input;
    }

    // Đọc ảnh, thu nhỏ, xoay đúng chiều EXIF và nén JPEG.
    // Phương thức này phải được gọi trong luồng nền.
    public static byte[] compress(
            Context context,
            Uri uri
    ) throws IOException {

        if (context == null || uri == null) {
            throw new IllegalArgumentException(
                    "Context hoặc URI ảnh không hợp lệ"
            );
        }

        Context appContext = context.getApplicationContext();

        if (appContext == null) {
            appContext = context;
        }

        Bitmap decoded = null;
        Bitmap output = null;

        try {

            // 1. Đọc kích thước ảnh trước khi giải mã.
            BitmapFactory.Options bounds =
                    new BitmapFactory.Options();

            bounds.inJustDecodeBounds = true;

            try (InputStream in = openStream(appContext, uri)) {

                BitmapFactory.decodeStream(
                        in,
                        null,
                        bounds
                );
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw new IOException("File ảnh không hợp lệ");
            }

            // 2. Chọn mức giải mã thu nhỏ để tiết kiệm RAM.
            int sample = 1;

            while (
                    bounds.outWidth / sample > MAX_SIZE * 2
                            || bounds.outHeight / sample > MAX_SIZE * 2
            ) {

                sample *= 2;
            }

            BitmapFactory.Options options =
                    new BitmapFactory.Options();

            options.inSampleSize = sample;

            try (InputStream in = openStream(appContext, uri)) {

                decoded = BitmapFactory.decodeStream(
                        in,
                        null,
                        options
                );
            }

            if (decoded == null) {
                throw new IOException("Không đọc được dữ liệu ảnh");
            }

            // 3. Đọc thông tin xoay ảnh EXIF.
            int rotation = 0;

            try (InputStream in = openStream(appContext, uri)) {

                ExifInterface exif = new ExifInterface(in);

                int orientation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                );

                switch (orientation) {

                    case ExifInterface.ORIENTATION_ROTATE_90:
                        rotation = 90;
                        break;

                    case ExifInterface.ORIENTATION_ROTATE_180:
                        rotation = 180;
                        break;

                    case ExifInterface.ORIENTATION_ROTATE_270:
                        rotation = 270;
                        break;

                    default:
                        break;
                }

            } catch (Exception ignored) {
                // Nếu ảnh không có EXIF hợp lệ,
                // giữ nguyên hướng ảnh ban đầu.
            }

            // 4. Thu nhỏ cạnh dài tối đa 1280px.
            float ratio = Math.min(
                    1f,
                    (float) MAX_SIZE
                            / Math.max(
                            decoded.getWidth(),
                            decoded.getHeight()
                    )
            );

            Matrix matrix = new Matrix();

            matrix.postScale(ratio, ratio);

            if (rotation != 0) {
                matrix.postRotate(rotation);
            }

            output = Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.getWidth(),
                    decoded.getHeight(),
                    matrix,
                    true
            );

            if (output == null) {
                throw new IOException("Không thể xử lý ảnh");
            }

            // 5. Nén thành JPEG.
            try (ByteArrayOutputStream bos =
                         new ByteArrayOutputStream()) {

                boolean compressed = output.compress(
                        Bitmap.CompressFormat.JPEG,
                        QUALITY,
                        bos
                );

                if (!compressed) {
                    throw new IOException("Không thể nén ảnh JPEG");
                }

                byte[] result = bos.toByteArray();

                if (result.length == 0) {
                    throw new IOException("Dữ liệu ảnh sau nén bị rỗng");
                }

                return result;
            }

        } finally {

            // 6. Giải phóng Bitmap sau khi hoàn thành nén.
            if (output != null && !output.isRecycled()) {
                output.recycle();
            }

            if (decoded != null
                    && decoded != output
                    && !decoded.isRecycled()) {

                decoded.recycle();
            }
        }
    }
}
