package com.codeid.lostfoundkampus.models;

public class User {
    private String id;
    private String idKampus;
    private String namaLengkap;
    private String noHp;
    private String passwordHash;
    private String salt;
    private long tanggalDaftar;

    public User() {}

    public User(String id, String idKampus, String namaLengkap, String noHp, String passwordHash, String salt, long tanggalDaftar) {
        this.id = id;
        this.idKampus = idKampus;
        this.namaLengkap = namaLengkap;
        this.noHp = noHp;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.tanggalDaftar = tanggalDaftar;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdKampus() { return idKampus; }
    public void setIdKampus(String idKampus) { this.idKampus = idKampus; }
    public String getNamaLengkap() { return namaLengkap; }
    public void setNamaLengkap(String namaLengkap) { this.namaLengkap = namaLengkap; }
    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) { this.noHp = noHp; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }
    public long getTanggalDaftar() { return tanggalDaftar; }
    public void setTanggalDaftar(long tanggalDaftar) { this.tanggalDaftar = tanggalDaftar; }
}
