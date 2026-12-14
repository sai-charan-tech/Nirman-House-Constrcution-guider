package com.nirman.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nirman.app.R;
import com.nirman.app.models.DatasetItem;

import java.util.List;

public class DatasetAdapter extends RecyclerView.Adapter<DatasetAdapter.ViewHolder> {

    private final List<DatasetItem> items;

    public DatasetAdapter(List<DatasetItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dataset, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DatasetItem item = items.get(position);
        holder.icon.setImageResource(item.iconRes);
        holder.name.setText(item.name);
        holder.description.setText(item.description);
        holder.status.setText(item.statusLabel);
        boolean available = "Available".equalsIgnoreCase(item.statusLabel);
        int color = available
                ? holder.itemView.getContext().getColor(R.color.status_safe)
                : holder.itemView.getContext().getColor(R.color.status_caution);
        holder.status.getBackground().setTint(color);
        holder.status.setTextColor(0xFFFFFFFF);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView name, description, status;
        ViewHolder(View v) {
            super(v);
            icon = v.findViewById(R.id.datasetIcon);
            name = v.findViewById(R.id.datasetName);
            description = v.findViewById(R.id.datasetDescription);
            status = v.findViewById(R.id.datasetStatus);
        }
    }
}