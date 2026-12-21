package com.codeid.lostfoundkampus.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "lostfound_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_NAMA = "nama";
    private static final String KEY_ID_KAMPUS = "id_kampus";
    private static final String KEY_NO_HP = "no_hp";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void createSession(int userId, String nama, String idKampus, String noHp) {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putInt(KEY_USER_ID, userId)
                .putString(KEY_NAMA, nama)
                .putString(KEY_ID_KAMPUS, idKampus)
                .putString(KEY_NO_HP, noHp)
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, false) && prefs.getInt(KEY_USER_ID, -1) != -1;
    }

    public int getUserId() { return prefs.getInt(KEY_USER_ID, -1); }
    public String getNama() { return prefs.getString(KEY_NAMA, ""); }
    public String getIdKampus() { return prefs.getString(KEY_ID_KAMPUS, ""); }
    public String getNoHp() { return prefs.getString(KEY_NO_HP, ""); }

    public void logout() {
        prefs.edit().clear().apply();
    }
}
