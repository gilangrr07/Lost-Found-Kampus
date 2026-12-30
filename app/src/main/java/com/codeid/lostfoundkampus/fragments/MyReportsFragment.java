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
import com.codeid.lostfoundkampus.activities.DetailReportActivity;
import com.codeid.lostfoundkampus.adapters.ReportAdapter;
import com.codeid.lostfoundkampus.database.ReportRepository;
import com.codeid.lostfoundkampus.models.Report;
import com.codeid.lostfoundkampus.utils.SessionManager;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MyReportsFragment extends Fragment {
    private ReportAdapter adapter;
    private TextView tvEmpty;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_my_reports, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView rv = view.findViewById(R.id.rvMyReports);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        adapter = new ReportAdapter(report -> {
            Intent i = new Intent(requireContext(), DetailReportActivity.class);
            i.putExtra(DetailReportActivity.EXTRA_ID, report.getId());
            startActivity(i);
        });
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        if (!isAdded()) return;
        String userId = new SessionManager(requireContext()).getUserId();
        executor.execute(() -> {
            List<Report> list = new ReportRepository(requireContext().getApplicationContext()).getByUser(userId);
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
