package com.transplant.model;

public class TransportTeam {
    public enum Type {
        HELICOPTER, AMBULANCE
    }

    private String id;
    private Type type;
    private boolean isAvailable;
    private String currentRegion;

    public TransportTeam() {}

    public TransportTeam(String id, Type type, boolean isAvailable, String currentRegion) {
        this.id = id;
        this.type = type;
        this.isAvailable = isAvailable;
        this.currentRegion = currentRegion;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }

    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean isAvailable) { this.isAvailable = isAvailable; }

    public String getCurrentRegion() { return currentRegion; }
    public void setCurrentRegion(String currentRegion) { this.currentRegion = currentRegion; }
}
