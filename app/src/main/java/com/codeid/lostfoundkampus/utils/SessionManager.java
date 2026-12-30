package com.codeid.lostfoundkampus.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.io.IOException;

public class SessionManager {
    private static final String PREF_NAME = "lostfound_session_v2";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_NAMA = "nama";
    private static final String KEY_ID_KAMPUS = "id_kampus";
    private static final String KEY_NO_HP = "no_hp";

    private final TokenStore tokens;
    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        tokens = new TokenStore(context);
    }

    public void createSession(String userId, String nama, String idKampus, String noHp) {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putString(KEY_USER_ID, userId)
                .putString(KEY_NAMA, nama)
                .putString(KEY_ID_KAMPUS, idKampus)
                .putString(KEY_NO_HP, noHp)
                .apply();
    }

    public boolean isLoggedIn() {
        JSONObject s = tokens.get();
        return prefs.getBoolean(KEY_LOGGED_IN, false)
                && !getUserId().isEmpty()
                && s != null && !s.optString("access_token").isEmpty();
    }

    public String getUserId() { return prefs.getString(KEY_USER_ID, ""); }
    public String getNama() { return prefs.getString(KEY_NAMA, ""); }
    public String getIdKampus() { return prefs.getString(KEY_ID_KAMPUS, ""); }
    public String getNoHp() { return prefs.getString(KEY_NO_HP, ""); }

    public void clearLocal() {
        prefs.edit().clear().apply();
        tokens.clear();
    }

    public void logout() {
        org.json.JSONObject s = tokens.get();
        clearLocal();
        if (s != null) {
            // SupabaseClient.revoke already handles its own exceptions
            new Thread(() -> SupabaseClient.revoke(s.optString("access_token"))).start();
        }
    }
}
