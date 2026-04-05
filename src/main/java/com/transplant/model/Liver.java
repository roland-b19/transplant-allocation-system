package com.transplant.model;

import java.time.LocalDateTime;

public class Liver extends Organ {

    public Liver() {
        super();
    }

    public Liver(String id, String donorId, String originHospitalId, LocalDateTime extractionTimestamp) {
        super(id, donorId, originHospitalId, extractionTimestamp);
    }

    @Override
    public int getViabilityHours() {
        return 12;
    }
}
