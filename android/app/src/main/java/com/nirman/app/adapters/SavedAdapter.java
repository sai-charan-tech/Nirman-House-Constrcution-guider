package com.nirman.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nirman.app.R;
import com.nirman.app.db.SavedLocationEntity;
import com.nirman.app.utils.FormatUtils;

import java.util.List;

public class SavedAdapter extends RecyclerView.Adapter<SavedAdapter.ViewHolder> {

    public interface OnSavedActionListener {
        void onOpen(SavedLocationEntity location);
        void onRemove(SavedLocationEntity location);
    }

    private final List<SavedLocationEntity> locations;
    private final OnSavedActionListener listener;

    public SavedAdapter(List<SavedLocationEntity> locations, OnSavedActionListener listener) {
        this.locations = locations;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_saved, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SavedLocationEntity location = locations.get(position);
        holder.location.setText(FormatUtils.coordinate(location.latitude, location.longitude));
        holder.note.setText(location.address != null ? location.address
                : (location.note != null ? location.note : ""));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onOpen(location);
        });
        holder.buttonRemove.setOnClickListener(v -> {
            if (listener != null) listener.onRemove(location);
        });
    }

    @Override
    public int getItemCount() {
        return locations.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView location;
        final TextView note;
        final View buttonRemove;

        ViewHolder(View itemView) {
            super(itemView);
            location = itemView.findViewById(R.id.text_location);
            note = itemView.findViewById(R.id.text_note);
            buttonRemove = itemView.findViewById(R.id.button_remove);
        }
    }
}
