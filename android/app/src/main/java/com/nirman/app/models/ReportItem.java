package com.nirman.app.models;

public class ReportItem {
    public String location;
    public String date;
    public RiskStatus status;

    public ReportItem(String location, String date, RiskStatus status) {
        this.location = location;
        this.date = date;
        this.status = status;
    }
}