package com.transplant.model;

public class Hospital {
    private String id;
    private String name;
    private String region;
    private double latitude;
    private double longitude;
    private boolean hasHeliport;

    public Hospital() {}

    public Hospital(String id, String name, String region, double latitude, double longitude, boolean hasHeliport) {
        setId(id);
        setName(name);
        setRegion(region);
        setLatitude(latitude);
        setLongitude(longitude);
        setHasHeliport(hasHeliport);
    }

    public String getId() { return id; }
    public void setId(String id) { 
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("ID cannot be empty");
        this.id = id; 
    }

    public String getName() { return name; }
    public void setName(String name) { 
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Name cannot be empty");
        this.name = name; 
    }

    public String getRegion() { return region; }
    public void setRegion(String region) { 
        if (region == null || region.trim().isEmpty()) throw new IllegalArgumentException("Region cannot be empty");
        this.region = region; 
    }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { 
        if (latitude < -90 || latitude > 90) throw new IllegalArgumentException("Latitude must be between -90 and 90");
        this.latitude = latitude; 
    }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { 
        if (longitude < -180 || longitude > 180) throw new IllegalArgumentException("Longitude must be between -180 and 180");
        this.longitude = longitude; 
    }
    
    public boolean isHasHeliport() { return hasHeliport; }
    public void setHasHeliport(boolean hasHeliport) { this.hasHeliport = hasHeliport; }
}
