package com.transplant.model;

public class Donor extends Person {
    private String causeOfDeath;

    public Donor() {}

    public Donor(String id, String name, String bloodType, String region, String causeOfDeath) {
        super(id, name, bloodType, region);
        this.causeOfDeath = causeOfDeath;
    }

    public String getCauseOfDeath() { return causeOfDeath; }
    public void setCauseOfDeath(String causeOfDeath) { this.causeOfDeath = causeOfDeath; }
}
