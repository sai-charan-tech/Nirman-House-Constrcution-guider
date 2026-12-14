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
import com.nirman.app.models.RiskCardItem;

import java.util.List;

public class ResultCardAdapter extends RecyclerView.Adapter<ResultCardAdapter.ViewHolder> {

    public interface OnCardClickListener {
        void onCardClick(RiskCardItem item);
    }

    private final List<RiskCardItem> items;
    private final OnCardClickListener listener;

    public ResultCardAdapter(List<RiskCardItem> items, OnCardClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_result_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RiskCardItem item = items.get(position);
        holder.title.setText(item.title);
        holder.status.setText(item.statusLabel);
        holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), item.level.colorRes()));
        holder.iconBg.setBackgroundResource(item.level.chipDrawableRes());
        holder.icon.setImageResource(item.iconRes);
        holder.icon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), item.level.colorRes()));
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onCardClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView status;
        final ImageView icon;
        final View iconBg;

        ViewHolder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.text_title);
            status = itemView.findViewById(R.id.text_status);
            icon = itemView.findViewById(R.id.icon_card);
            iconBg = (View) icon.getParent();
        }
    }
}
