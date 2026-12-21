package com.codeid.lostfoundkampus.utils;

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
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + wa));
        if (intent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(intent);
        } else {
            Toast.makeText(context, "WhatsApp tidak tersedia", Toast.LENGTH_SHORT).show();
        }
    }
}
