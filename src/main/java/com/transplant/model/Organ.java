package com.transplant.model;

import java.time.LocalDateTime;

public abstract class Organ {
    private String id;
    private String donorId;
    private String originHospitalId;
    private LocalDateTime extractionTimestamp;

    public Organ() {}

    public Organ(String id, String donorId, String originHospitalId, LocalDateTime extractionTimestamp) {
        setId(id);
        setDonorId(donorId);
        setOriginHospitalId(originHospitalId);
        setExtractionTimestamp(extractionTimestamp);
    }

    public String getId() { return id; }
    public void setId(String id) { 
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("Organ ID cannot be empty");
        this.id = id; 
    }

    public String getDonorId() { return donorId; }
    public void setDonorId(String donorId) { 
        if (donorId == null || donorId.trim().isEmpty()) throw new IllegalArgumentException("Donor ID cannot be empty");
        this.donorId = donorId; 
    }

    public String getOriginHospitalId() { return originHospitalId; }
    public void setOriginHospitalId(String originHospitalId) { 
        if (originHospitalId == null || originHospitalId.trim().isEmpty()) throw new IllegalArgumentException("Origin Hospital ID cannot be empty");
        this.originHospitalId = originHospitalId; 
    }

    public LocalDateTime getExtractionTimestamp() { return extractionTimestamp; }
    public void setExtractionTimestamp(LocalDateTime extractionTimestamp) { 
        if (extractionTimestamp == null) throw new IllegalArgumentException("Extraction timestamp cannot be null");
        this.extractionTimestamp = extractionTimestamp; 
    }

    public abstract int getViabilityHours();
}
