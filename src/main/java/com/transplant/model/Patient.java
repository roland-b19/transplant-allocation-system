package com.transplant.model;

public class Patient extends Person implements Comparable<Patient> {
    private String requiredOrganType;
    private int urgencyScore; // 1-10, 10 is critical
    private int timeWaitingDays;
    private String hospitalId;

    public Patient() {}

    public Patient(String id, String name, String bloodType, String region, String requiredOrganType, int urgencyScore, int timeWaitingDays, String hospitalId) {
        super(id, name, bloodType, region);
        setRequiredOrganType(requiredOrganType);
        setUrgencyScore(urgencyScore);
        setTimeWaitingDays(timeWaitingDays);
        setHospitalId(hospitalId);
    }

    public String getRequiredOrganType() { return requiredOrganType; }
    public void setRequiredOrganType(String requiredOrganType) { 
        if (requiredOrganType == null || !requiredOrganType.matches("(?i)^(Heart|Liver|Kidney)$")) throw new IllegalArgumentException("Invalid Organ Type");
        this.requiredOrganType = requiredOrganType; 
    }

    public int getUrgencyScore() { return urgencyScore; }
    public void setUrgencyScore(int urgencyScore) { 
        if (urgencyScore < 1 || urgencyScore > 10) throw new IllegalArgumentException("Urgency must be between 1 and 10");
        this.urgencyScore = urgencyScore; 
    }

    public int getTimeWaitingDays() { return timeWaitingDays; }
    public void setTimeWaitingDays(int timeWaitingDays) { 
        if (timeWaitingDays < 0) throw new IllegalArgumentException("Wait days cannot be negative");
        this.timeWaitingDays = timeWaitingDays; 
    }

    public String getHospitalId() { return hospitalId; }
    public void setHospitalId(String hospitalId) {
        if (hospitalId == null || hospitalId.trim().isEmpty()) throw new IllegalArgumentException("Hospital ID cannot be empty");
        this.hospitalId = hospitalId;
    }

    @Override
    public int compareTo(Patient other) {
        // Higher urgency score comes first
        if (this.urgencyScore != other.urgencyScore) {
            return Integer.compare(other.urgencyScore, this.urgencyScore); // Descending
        }
        // If urgency is the same, longer waiting time comes first
        return Integer.compare(other.timeWaitingDays, this.timeWaitingDays); // Descending
    }
}
