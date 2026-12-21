package com.codeid.lostfoundkampus.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.activities.AddEditReportActivity;
import com.codeid.lostfoundkampus.activities.DetailReportActivity;
import com.codeid.lostfoundkampus.activities.SearchActivity;
import com.codeid.lostfoundkampus.adapters.ReportAdapter;
import com.codeid.lostfoundkampus.database.ReportRepository;
import com.codeid.lostfoundkampus.models.Report;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {
    private ReportAdapter adapter;
    private TextView tvEmpty;
    private String currentFilter = "SEMUA";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView rv = view.findViewById(R.id.rvReports);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        TabLayout tabLayout = view.findViewById(R.id.tabLayout);
        FloatingActionButton fab = view.findViewById(R.id.fabAdd);
        View tvSearch = view.findViewById(R.id.tvSearch);

        adapter = new ReportAdapter(report -> {
            Intent i = new Intent(requireContext(), DetailReportActivity.class);
            i.putExtra(DetailReportActivity.EXTRA_ID, report.getId());
            startActivity(i);
        });
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        tabLayout.addTab(tabLayout.newTab().setText(R.string.semua));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.barang_hilang));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.barang_ditemukan));
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 1) currentFilter = Report.JENIS_HILANG;
                else if (tab.getPosition() == 2) currentFilter = Report.JENIS_DITEMUKAN;
                else currentFilter = "SEMUA";
                loadData();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        fab.setOnClickListener(v -> startActivity(new Intent(requireContext(), AddEditReportActivity.class)));
        tvSearch.setOnClickListener(v -> startActivity(new Intent(requireContext(), SearchActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        if (!isAdded()) return;
        final String filter = currentFilter;
        executor.execute(() -> {
            List<Report> list = new ReportRepository(requireContext().getApplicationContext()).getAll(filter);
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                adapter.setItems(list);
                tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    @Override
    public void onDestroy() { super.onDestroy(); executor.shutdown(); }
}
