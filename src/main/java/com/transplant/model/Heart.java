package com.transplant.model;

import java.time.LocalDateTime;

public class Heart extends Organ {

    public Heart() {
        super();
    }

    public Heart(String id, String donorId, String originHospitalId, LocalDateTime extractionTimestamp) {
        super(id, donorId, originHospitalId, extractionTimestamp);
    }

    @Override
    public int getViabilityHours() {
        return 6;
    }
}
