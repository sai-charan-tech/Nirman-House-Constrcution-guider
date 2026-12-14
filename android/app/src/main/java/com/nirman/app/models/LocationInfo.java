package com.nirman.app.models;

public class LocationInfo {
    public String name;
    public String city;
    public double lat;
    public double lng;
    public String area;

    public LocationInfo(String name, String city, double lat, double lng, String area) {
        this.name = name;
        this.city = city;
        this.lat = lat;
        this.lng = lng;
        this.area = area;
    }
}