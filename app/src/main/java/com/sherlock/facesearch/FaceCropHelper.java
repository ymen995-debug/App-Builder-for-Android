package com.sherlock.facesearch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Loads bitmaps with proper EXIF orientation and crops a selected face with padding.
 */
public final class FaceCropHelper {

    private FaceCropHelper() {}

    @Nullable
    public static Bitmap loadOrientedBitmap(Context context, Uri uri, int maxDim) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            BitmapFactory.decodeStream(is, null, bounds);
        }

        int sampleSize = 1;
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2;
        }

        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = sampleSize;
        Bitmap decoded;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            decoded = BitmapFactory.decodeStream(is, null, decodeOpts);
        }
        if (decoded == null) return null;

        int rotation = getExifRotation(context, uri);
        if (rotation == 0) {
            return decoded;
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(rotation);
        Bitmap rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
        if (rotated != decoded) {
            decoded.recycle();
        }
        return rotated;
    }

    private static int getExifRotation(Context context, Uri uri) {
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return 0;
            ExifInterface exif = new ExifInterface(is);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            );
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException ignored) {
            return 0;
        }
    }

    public static Bitmap cropFaceWithMargin(Bitmap source, @Nullable Rect faceRect) {
        if (faceRect == null) {
            return source;
        }
        int padX = (int) (faceRect.width() * 0.25f);
        int padY = (int) (faceRect.height() * 0.25f);

        int left = Math.max(0, faceRect.left - padX);
        int top = Math.max(0, faceRect.top - padY);
        int right = Math.min(source.getWidth(), faceRect.right + padX);
        int bottom = Math.min(source.getHeight(), faceRect.bottom + padY);

        int width = Math.max(1, right - left);
        int height = Math.max(1, bottom - top);
        return Bitmap.createBitmap(source, left, top, width, height);
    }

    public static File saveTempJpeg(Context context, Bitmap bitmap, String fileName) throws IOException {
        File outFile = new File(context.getCacheDir(), fileName);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos);
            fos.flush();
        }
        return outFile;
    }
}
