package com.codeid.lostfoundkampus.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DateUtils {
    private static final SimpleDateFormat INPUT = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private static final SimpleDateFormat DISPLAY = new SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));

    public static String formatDisplay(String yyyyMMdd) {
        if (yyyyMMdd == null || yyyyMMdd.isEmpty()) return "-";
        try {
            Date d = INPUT.parse(yyyyMMdd);
            if (d == null) return yyyyMMdd;
            return DISPLAY.format(d);
        } catch (ParseException e) {
            return yyyyMMdd;
        }
    }

    public static String formatDisplayFromMillis(long millis) {
        if (millis <= 0) return "-";
        return DISPLAY.format(new Date(millis));
    }

    public static String todayIso() {
        return INPUT.format(new Date());
    }
}
