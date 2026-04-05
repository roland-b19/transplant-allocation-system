package com.transplant.model;

public abstract class Person {
    private String id;
    private String name;
    private String bloodType;
    private String region;

    public Person() {}

    public Person(String id, String name, String bloodType, String region) {
        setId(id);
        setName(name);
        setBloodType(bloodType);
        setRegion(region);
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

    public String getBloodType() { return bloodType; }
    public void setBloodType(String bloodType) { 
        if (bloodType == null || !bloodType.matches("^(A|B|AB|O)[+-]$")) throw new IllegalArgumentException("Invalid Blood Type");
        this.bloodType = bloodType; 
    }

    public String getRegion() { return region; }
    public void setRegion(String region) { 
        if (region == null || region.trim().isEmpty()) throw new IllegalArgumentException("Region cannot be empty");
        this.region = region; 
    }
}
