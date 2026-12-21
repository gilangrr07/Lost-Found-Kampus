package com.codeid.lostfoundkampus.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "lostfound_kampus.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_USERS = "pengguna";
    public static final String TABLE_REPORTS = "laporan";

    public static final String U_ID = "id_pengguna";
    public static final String U_ID_KAMPUS = "id_kampus";
    public static final String U_NAMA = "nama_lengkap";
    public static final String U_NO_HP = "no_hp";
    public static final String U_PASSWORD_HASH = "password_hash";
    public static final String U_SALT = "salt";
    public static final String U_TANGGAL_DAFTAR = "tanggal_daftar";

    public static final String R_ID = "id_laporan";
    public static final String R_JENIS = "jenis_laporan";
    public static final String R_NAMA = "nama_barang";
    public static final String R_LOKASI = "lokasi_temu";
    public static final String R_NO_HP = "no_hp_pelapor";
    public static final String R_DESKRIPSI = "deskripsi_barang";
    public static final String R_TGL_KEJADIAN = "tanggal_kejadian";
    public static final String R_TGL_LAPORAN = "tanggal_laporan";
    public static final String R_STATUS = "status_laporan";
    public static final String R_FOTO = "foto_barang";
    public static final String R_ID_PENGGUNA = "id_pengguna";

    private static final String CREATE_USERS = "CREATE TABLE " + TABLE_USERS + " ("
            + U_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + U_ID_KAMPUS + " TEXT NOT NULL UNIQUE, "
            + U_NAMA + " TEXT NOT NULL, "
            + U_NO_HP + " TEXT NOT NULL, "
            + U_PASSWORD_HASH + " TEXT NOT NULL, "
            + U_SALT + " TEXT NOT NULL, "
            + U_TANGGAL_DAFTAR + " INTEGER NOT NULL"
            + ");";

    private static final String CREATE_REPORTS = "CREATE TABLE " + TABLE_REPORTS + " ("
            + R_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + R_JENIS + " TEXT NOT NULL CHECK(" + R_JENIS + " IN ('HILANG','DITEMUKAN')), "
            + R_NAMA + " TEXT NOT NULL, "
            + R_LOKASI + " TEXT NOT NULL, "
            + R_NO_HP + " TEXT NOT NULL, "
            + R_DESKRIPSI + " TEXT, "
            + R_TGL_KEJADIAN + " TEXT NOT NULL, "
            + R_TGL_LAPORAN + " INTEGER NOT NULL, "
            + R_STATUS + " TEXT NOT NULL DEFAULT 'AKTIF' CHECK(" + R_STATUS + " IN ('AKTIF','DITEMUKAN','DIKEMBALIKAN')), "
            + R_FOTO + " TEXT, "
            + R_ID_PENGGUNA + " INTEGER NOT NULL, "
            + "FOREIGN KEY(" + R_ID_PENGGUNA + ") REFERENCES " + TABLE_USERS + "(" + U_ID + ")"
            + ");";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_USERS);
        db.execSQL(CREATE_REPORTS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_REPORTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }
}
