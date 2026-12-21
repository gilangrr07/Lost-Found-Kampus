package com.codeid.lostfoundkampus.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.adapters.ReportAdapter;
import com.codeid.lostfoundkampus.database.ReportRepository;
import com.codeid.lostfoundkampus.models.Report;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SearchActivity extends AppCompatActivity {
    private ReportAdapter adapter;
    private TextView tvEmpty;
    private EditText etSearch;
    private ChipGroup chipGroup;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pending;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        etSearch = findViewById(R.id.etSearch);
        tvEmpty = findViewById(R.id.tvEmpty);
        chipGroup = findViewById(R.id.chipGroup);
        RecyclerView rv = findViewById(R.id.rvResults);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReportAdapter(report -> {
            Intent i = new Intent(this, DetailReportActivity.class);
            i.putExtra(DetailReportActivity.EXTRA_ID, report.getId());
            startActivity(i);
        });
        rv.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { scheduleSearch(); }
        });
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> scheduleSearch());

        // initial
        doSearch();
    }

    private void scheduleSearch() {
        if (pending != null) handler.removeCallbacks(pending);
        pending = this::doSearch;
        handler.postDelayed(pending, 300);
    }

    private void doSearch() {
        String keyword = etSearch.getText() == null ? "" : etSearch.getText().toString();
        String filter = "SEMUA";
        int checked = chipGroup.getCheckedChipId();
        if (checked == R.id.chipHilang) filter = Report.JENIS_HILANG;
        else if (checked == R.id.chipDitemukan) filter = Report.JENIS_DITEMUKAN;
        final String f = filter;
        executor.execute(() -> {
            List<Report> list = new ReportRepository(getApplicationContext()).search(keyword, f);
            runOnUiThread(() -> {
                adapter.setItems(list);
                tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    @Override
    protected void onDestroy() { super.onDestroy(); executor.shutdown(); if (pending != null) handler.removeCallbacks(pending); }
}
