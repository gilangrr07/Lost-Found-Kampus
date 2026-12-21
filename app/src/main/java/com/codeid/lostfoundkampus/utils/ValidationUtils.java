package com.codeid.lostfoundkampus.utils;

import android.text.TextUtils;
import android.util.Patterns;

public class ValidationUtils {
    public static boolean isValidIdKampus(String id) {
        return id != null && id.trim().matches("[A-Za-z0-9]{5,20}");
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        String p = phone.trim().replace(" ", "").replace("-", "");
        return p.matches("^(\\+62|62|0)[0-9]{8,13}$");
    }

    public static String normalizePhoneForWa(String phone) {
        if (phone == null) return "";
        String p = phone.trim().replace(" ", "").replace("-", "").replace("+", "");
        if (p.startsWith("0")) p = "62" + p.substring(1);
        return p;
    }

    public static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }
}
