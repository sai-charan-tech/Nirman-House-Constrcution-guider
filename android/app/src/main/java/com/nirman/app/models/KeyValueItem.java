package com.nirman.app.models;

public class KeyValueItem {
    public String key;
    public String value;
    public int iconRes;

    public KeyValueItem(String key, String value) {
        this.key = key;
        this.value = value;
        this.iconRes = 0;
    }

    public KeyValueItem(String key, String value, int iconRes) {
        this.key = key;
        this.value = value;
        this.iconRes = iconRes;
    }
}