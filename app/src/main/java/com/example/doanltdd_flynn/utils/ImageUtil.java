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
    private static final int MAX_SIZE = 1280;   // cạnh dài tối đa (px)
    private static final int QUALITY = 80;      // chất lượng JPEG

    private ImageUtil() {
    }

    // Đọc ảnh từ Uri, thu nhỏ + xoay đúng chiều + nén JPEG. Gọi ở luồng nền.
    public static byte[] compress(Context context, Uri uri) throws IOException {
        // 1. Đọc kích thước để chọn tỉ lệ thu nhỏ khi giải mã (tiết kiệm RAM)
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / sample > MAX_SIZE * 2 || bounds.outHeight / sample > MAX_SIZE * 2) {
            sample *= 2;
        }

        // 2. Giải mã thật
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) throw new IOException("Không đọc được ảnh");

        // 3. Xoay theo EXIF (ảnh chụp bằng camera thường bị lệch chiều)
        int rotation = 0;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            ExifInterface exif = new ExifInterface(in);
            switch (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL)) {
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
        }

        // 4. Thu nhỏ về tối đa MAX_SIZE
        float ratio = Math.min(1f, (float) MAX_SIZE / Math.max(bitmap.getWidth(), bitmap.getHeight()));
        Matrix matrix = new Matrix();
        matrix.postScale(ratio, ratio);
        matrix.postRotate(rotation);
        Bitmap out = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        out.compress(Bitmap.CompressFormat.JPEG, QUALITY, bos);
        return bos.toByteArray();
    }
}
