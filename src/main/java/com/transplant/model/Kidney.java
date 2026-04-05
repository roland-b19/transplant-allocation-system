package com.transplant.model;

import java.time.LocalDateTime;

public class Kidney extends Organ {

    public Kidney() {
        super();
    }

    public Kidney(String id, String donorId, String originHospitalId, LocalDateTime extractionTimestamp) {
        super(id, donorId, originHospitalId, extractionTimestamp);
    }

    @Override
    public int getViabilityHours() {
        return 36;
    }
}
