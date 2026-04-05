package com.transplant.model;

import java.time.LocalDateTime;

public class MatchRecord {
    public enum Status {
        IN_TRANSIT, SUCCESS, FAILED
    }

    private String id;
    private String organId;
    private String patientId;
    private String transportTeamId;
    private LocalDateTime matchTimestamp;
    private Status status;

    public MatchRecord() {}

    public MatchRecord(String id, String organId, String patientId, String transportTeamId, LocalDateTime matchTimestamp, Status status) {
        this.id = id;
        this.organId = organId;
        this.patientId = patientId;
        this.transportTeamId = transportTeamId;
        this.matchTimestamp = matchTimestamp;
        this.status = status;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getOrganId() { return organId; }
    public void setOrganId(String organId) { this.organId = organId; }

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getTransportTeamId() { return transportTeamId; }
    public void setTransportTeamId(String transportTeamId) { this.transportTeamId = transportTeamId; }

    public LocalDateTime getMatchTimestamp() { return matchTimestamp; }
    public void setMatchTimestamp(LocalDateTime matchTimestamp) { this.matchTimestamp = matchTimestamp; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
