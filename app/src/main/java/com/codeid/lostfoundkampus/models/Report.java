package com.codeid.lostfoundkampus.models;

public class Report {
    public static final String JENIS_HILANG = "HILANG";
    public static final String JENIS_DITEMUKAN = "DITEMUKAN";
    public static final String STATUS_AKTIF = "AKTIF";
    public static final String STATUS_DITEMUKAN = "DITEMUKAN";
    public static final String STATUS_DIKEMBALIKAN = "DIKEMBALIKAN";

    private int id;
    private String jenisLaporan;
    private String namaBarang;
    private String lokasiTemu;
    private String noHpPelapor;
    private String deskripsiBarang;
    private String tanggalKejadian;
    private long tanggalLaporan;
    private String statusLaporan;
    private String fotoBarang;
    private String idPengguna;

    public Report() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getJenisLaporan() { return jenisLaporan; }
    public void setJenisLaporan(String jenisLaporan) { this.jenisLaporan = jenisLaporan; }
    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }
    public String getLokasiTemu() { return lokasiTemu; }
    public void setLokasiTemu(String lokasiTemu) { this.lokasiTemu = lokasiTemu; }
    public String getNoHpPelapor() { return noHpPelapor; }
    public void setNoHpPelapor(String noHpPelapor) { this.noHpPelapor = noHpPelapor; }
    public String getDeskripsiBarang() { return deskripsiBarang; }
    public void setDeskripsiBarang(String deskripsiBarang) { this.deskripsiBarang = deskripsiBarang; }
    public String getTanggalKejadian() { return tanggalKejadian; }
    public void setTanggalKejadian(String tanggalKejadian) { this.tanggalKejadian = tanggalKejadian; }
    public long getTanggalLaporan() { return tanggalLaporan; }
    public void setTanggalLaporan(long tanggalLaporan) { this.tanggalLaporan = tanggalLaporan; }
    public String getStatusLaporan() { return statusLaporan; }
    public void setStatusLaporan(String statusLaporan) { this.statusLaporan = statusLaporan; }
    public String getFotoBarang() { return fotoBarang; }
    public void setFotoBarang(String fotoBarang) { this.fotoBarang = fotoBarang; }
    public String getIdPengguna() { return idPengguna; }
    public void setIdPengguna(String idPengguna) { this.idPengguna = idPengguna; }
}
