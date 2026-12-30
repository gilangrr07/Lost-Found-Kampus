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
        if (!path.startsWith("/")) {
            try {
                byte[] data = SupabaseClient.download(
                        "/storage/v1/object/authenticated/foto-barang/" + path);
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(data, 0, data.length, o);
                int s = 1;
                while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= maxDim) s *= 2;
                o = new BitmapFactory.Options();
                o.inSampleSize = s;
                return BitmapFactory.decodeByteArray(data, 0, data.length, o);
            } catch (IOException e) {
                return null;
            }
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
        if (path == null || !path.startsWith("/")) return;
        File f = new File(path);
        if (f.exists()) f.delete();
    }
}