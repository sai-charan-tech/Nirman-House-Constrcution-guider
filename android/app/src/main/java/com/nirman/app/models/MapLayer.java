package com.nirman.app.models;

public class MapLayer {
    public int iconRes;
    public String title;
    public boolean enabled;

    public MapLayer(int iconRes, String title, boolean enabled) {
        this.iconRes = iconRes;
        this.title = title;
        this.enabled = enabled;
    }
}