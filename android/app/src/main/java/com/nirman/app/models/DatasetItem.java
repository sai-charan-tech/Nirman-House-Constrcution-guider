package com.nirman.app.models;

public class DatasetItem {
    public int iconRes;
    public String name;
    public String description;
    public String statusLabel;

    public DatasetItem(int iconRes, String name, String description, String statusLabel) {
        this.iconRes = iconRes;
        this.name = name;
        this.description = description;
        this.statusLabel = statusLabel;
    }
}