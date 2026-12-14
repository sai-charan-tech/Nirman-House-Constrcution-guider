package com.nirman.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nirman.app.R;
import com.nirman.app.models.AnalysisStep;

import java.util.List;

public class AnalysisStepAdapter extends RecyclerView.Adapter<AnalysisStepAdapter.ViewHolder> {

    private final List<AnalysisStep> steps;

    public AnalysisStepAdapter(List<AnalysisStep> steps) {
        this.steps = steps;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_analysis_step, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AnalysisStep step = steps.get(position);
        holder.label.setText(step.label);

        switch (step.state) {
            case COMPLETED:
                holder.icon.setImageResource(R.drawable.ic_check_circle);
                holder.icon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_green));
                break;
            case ANALYZING:
                holder.icon.setImageResource(R.drawable.ic_pending);
                holder.icon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_yellow));
                break;
            case WARNING:
                holder.icon.setImageResource(R.drawable.ic_warning);
                holder.icon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_yellow));
                break;
            case FAILED:
                holder.icon.setImageResource(R.drawable.ic_error);
                holder.icon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_red));
                break;
            case PENDING:
            default:
                holder.icon.setImageResource(R.drawable.ic_pending);
                holder.icon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_grey));
                break;
        }
    }

    @Override
    public int getItemCount() {
        return steps.size();
    }

    public void notifyStepChanged(int index) {
        notifyItemChanged(index);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView label;

        ViewHolder(View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.icon_status);
            label = itemView.findViewById(R.id.text_label);
        }
    }
}
