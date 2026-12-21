package com.codeid.lostfoundkampus.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class ImageUtils {
    public static String copyToPrivateStorage(Context context, Uri sourceUri) {
        try {
            File dir = new File(context.getFilesDir(), "report_images");
            if (!dir.exists()) dir.mkdirs();
            File outFile = new File(dir, "img_" + System.currentTimeMillis() + ".jpg");

            Bitmap bitmap = decodeSampled(context, sourceUri, 1024);
            if (bitmap == null) return null;
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos);
            }
            bitmap.recycle();
            return outFile.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap decodeSampled(Context context, Uri uri, int maxDim) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(is, null, bounds);
        }
        int sample = 1;
        int largest = Math.max(bounds.outWidth, bounds.outHeight);
        while (largest / (sample * 2) >= maxDim) sample *= 2;

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(is, null, opts);
        }
    }

    public static Bitmap loadBitmap(String path, int maxDim) {
        if (path == null) return null;
        if (ApiClient.isRemote(path)) {
            Bitmap bmp = ApiClient.downloadBitmap(path);
            if (bmp == null) return null;
            int w = bmp.getWidth(), h = bmp.getHeight();
            int largest = Math.max(w, h);
            if (largest <= maxDim) return bmp;
            float scale = (float) maxDim / largest;
            Bitmap scaled = Bitmap.createScaledBitmap(bmp, Math.round(w * scale), Math.round(h * scale), true);
            if (scaled != bmp) bmp.recycle();
            return scaled;
        }
        File f = new File(path);
        if (!f.exists()) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);
        int sample = 1;
        int largest = Math.max(bounds.outWidth, bounds.outHeight);
        while (largest / (sample * 2) >= maxDim) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, opts);
    }

    public static void deleteImageFile(String path) {
        if (path == null || ApiClient.isRemote(path)) return;
        File f = new File(path);
        if (f.exists()) f.delete();
    }
}
