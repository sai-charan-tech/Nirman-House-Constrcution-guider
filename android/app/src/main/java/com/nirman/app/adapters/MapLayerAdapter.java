package com.nirman.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.nirman.app.R;
import com.nirman.app.models.MapLayer;

import java.util.List;

public class MapLayerAdapter extends RecyclerView.Adapter<MapLayerAdapter.ViewHolder> {

    private final List<MapLayer> layers;

    public MapLayerAdapter(List<MapLayer> layers) {
        this.layers = layers;
    }

    public void resetAll() {
        for (MapLayer l : layers) l.enabled = false;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_map_layer, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MapLayer layer = layers.get(position);
        holder.icon.setImageResource(layer.iconRes);
        holder.title.setText(layer.title);
        holder.toggle.setOnCheckedChangeListener(null);
        holder.toggle.setChecked(layer.enabled);
        holder.toggle.setOnCheckedChangeListener((btn, checked) -> layer.enabled = checked);
    }

    @Override
    public int getItemCount() {
        return layers.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView title;
        SwitchMaterial toggle;
        ViewHolder(View v) {
            super(v);
            icon = v.findViewById(R.id.layerIcon);
            title = v.findViewById(R.id.layerTitle);
            toggle = v.findViewById(R.id.layerSwitch);
        }
    }
}