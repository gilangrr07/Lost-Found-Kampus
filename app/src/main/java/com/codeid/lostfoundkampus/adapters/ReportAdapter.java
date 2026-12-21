package com.codeid.lostfoundkampus.adapters;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.models.Report;
import com.codeid.lostfoundkampus.utils.DateUtils;
import com.codeid.lostfoundkampus.utils.ImageUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.os.Handler;
import android.os.Looper;

public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.VH> {
    public interface OnReportClickListener { void onClick(Report report); }

    private final List<Report> items = new ArrayList<>();
    private final OnReportClickListener listener;
    private final ExecutorService imgExecutor = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ReportAdapter(OnReportClickListener listener) { this.listener = listener; }

    public void setItems(List<Report> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_report, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Report r = items.get(position);
        h.tvNama.setText(r.getNamaBarang());
        h.tvLokasi.setText(r.getLokasiTemu());
        h.tvTanggal.setText(DateUtils.formatDisplay(r.getTanggalKejadian()));

        boolean isHilang = Report.JENIS_HILANG.equals(r.getJenisLaporan());
        h.tvJenis.setText(isHilang ? "Hilang" : "Ditemukan");
        h.tvJenis.setTextColor(Color.parseColor(isHilang ? "#B91C1C" : "#15803D"));
        h.tvJenis.getBackground().setTint(Color.parseColor(isHilang ? "#FEE2E2" : "#DCFCE7"));

        String status = r.getStatusLaporan() == null ? Report.STATUS_AKTIF : r.getStatusLaporan();
        String statusLabel;
        String statusBg; String statusFg;
        if (Report.STATUS_DIKEMBALIKAN.equals(status)) { statusLabel = "Dikembalikan"; statusBg = "#DBEAFE"; statusFg = "#1D4ED8"; }
        else if (Report.STATUS_DITEMUKAN.equals(status)) { statusLabel = "Ditemukan"; statusBg = "#DCFCE7"; statusFg = "#15803D"; }
        else { statusLabel = "Aktif"; statusBg = "#F1F5F9"; statusFg = "#475569"; }
        h.tvStatus.setText(statusLabel);
        h.tvStatus.setTextColor(Color.parseColor(statusFg));
        h.tvStatus.getBackground().setTint(Color.parseColor(statusBg));

        h.ivFoto.setImageResource(android.R.drawable.ic_menu_gallery);
        String path = r.getFotoBarang();
        h.ivFoto.setTag(path);
        if (path != null && !path.isEmpty()) {
            imgExecutor.execute(() -> {
                Bitmap bmp = ImageUtils.loadBitmap(path, 200);
                mainHandler.post(() -> {
                    if (path.equals(h.ivFoto.getTag())) {
                        if (bmp != null) h.ivFoto.setImageBitmap(bmp);
                        else h.ivFoto.setImageResource(android.R.drawable.ic_menu_report_image);
                    }
                });
            });
        }

        h.itemView.setOnClickListener(v -> { if (listener != null) listener.onClick(r); });
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivFoto; TextView tvJenis, tvStatus, tvNama, tvLokasi, tvTanggal;
        VH(@NonNull View v) {
            super(v);
            ivFoto = v.findViewById(R.id.ivFoto);
            tvJenis = v.findViewById(R.id.tvJenis);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvNama = v.findViewById(R.id.tvNamaBarang);
            tvLokasi = v.findViewById(R.id.tvLokasi);
            tvTanggal = v.findViewById(R.id.tvTanggal);
        }
    }
}
