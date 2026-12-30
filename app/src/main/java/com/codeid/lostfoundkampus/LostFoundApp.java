package com.codeid.lostfoundkampus;

import android.app.Application;
import com.codeid.lostfoundkampus.utils.SupabaseClient;

public class LostFoundApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        SupabaseClient.init(this);
    }
}