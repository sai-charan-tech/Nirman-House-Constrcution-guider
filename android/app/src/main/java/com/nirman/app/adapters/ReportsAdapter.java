package com.nirman.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nirman.app.R;
import com.nirman.app.db.ReportEntity;
import com.nirman.app.utils.FormatUtils;
import com.nirman.app.utils.RiskLevel;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ReportsAdapter extends RecyclerView.Adapter<ReportsAdapter.ViewHolder> {

    public interface OnReportClickListener {
        void onReportClick(ReportEntity report);
    }

    private final List<ReportEntity> reports;
    private final OnReportClickListener listener;

    public ReportsAdapter(List<ReportEntity> reports, OnReportClickListener listener) {
        this.reports = reports;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_report, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ReportEntity report = reports.get(position);
        holder.location.setText(FormatUtils.coordinate(report.latitude, report.longitude));
        holder.date.setText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
                .format(new Date(report.createdAtMillis)));
        holder.score.setText(String.format(Locale.US, "Score: %d / 100", report.overallScore));

        RiskLevel level = mapStatus(report.siteStatus);
        holder.status.setText(report.siteStatus == null ? "UNKNOWN" : report.siteStatus);
        holder.status.setBackgroundResource(level.chipDrawableRes());
        holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), level.colorRes()));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onReportClick(report);
        });
    }

    private RiskLevel mapStatus(String siteStatus) {
        if (siteStatus == null) return RiskLevel.UNKNOWN;
        switch (siteStatus) {
            case "GREEN": return RiskLevel.GOOD;
            case "YELLOW": return RiskLevel.CAUTION;
            case "RED": return RiskLevel.HIGH;
            default: return RiskLevel.UNKNOWN;
        }
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView location;
        final TextView date;
        final TextView score;
        final TextView status;

        ViewHolder(View itemView) {
            super(itemView);
            location = itemView.findViewById(R.id.text_location);
            date = itemView.findViewById(R.id.text_date);
            score = itemView.findViewById(R.id.text_score);
            status = itemView.findViewById(R.id.text_status);
        }
    }
}
