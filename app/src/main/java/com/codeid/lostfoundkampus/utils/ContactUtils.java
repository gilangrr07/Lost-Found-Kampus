package com.codeid.lostfoundkampus.utils;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

public class ContactUtils {
    public static void dialPhone(Context context, String phone) {
        String p = phone == null ? "" : phone.trim();
        Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + p));
        if (intent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(intent);
        } else {
            Toast.makeText(context, "Aplikasi telepon tidak tersedia", Toast.LENGTH_SHORT).show();
        }
    }

    public static void openWhatsApp(Context context, String phone) {
        String wa = ValidationUtils.normalizePhoneForWa(phone);
        if (wa.isEmpty()) {
            Toast.makeText(context, "Nomor WhatsApp tidak tersedia", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri uri = Uri.parse("https://wa.me/" + wa);
        if (startDirect(context, uri, "com.whatsapp")) return;
        if (startDirect(context, uri, "com.whatsapp.w4b")) return;
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, "WhatsApp tidak tersedia", Toast.LENGTH_SHORT).show();
        }
    }

    private static boolean startDirect(Context context, Uri uri, String packageName) {
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        intent.setPackage(packageName);
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }
}

