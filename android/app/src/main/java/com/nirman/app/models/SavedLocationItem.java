package com.nirman.app.models;

public class SavedLocationItem {
    public String name;
    public String coordinates;
    public RiskStatus status;

    public SavedLocationItem(String name, String coordinates, RiskStatus status) {
        this.name = name;
        this.coordinates = coordinates;
        this.status = status;
    }
}