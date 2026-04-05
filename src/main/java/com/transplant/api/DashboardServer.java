// DashboardServer.java
package com.transplant.api;

import com.transplant.service.TransplantAllocationService;
import com.transplant.model.*;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;

import java.util.HashMap;
import java.util.Map;
import java.time.LocalDateTime;
import java.util.List;

public class DashboardServer {
    private final TransplantAllocationService service;

    public DashboardServer(TransplantAllocationService service) {
        this.service = service;
    }

    public void start(int port) {
        Javalin app = Javalin.create(config -> {
            config.staticFiles.add("/public", Location.CLASSPATH);
        }).start(port);

        // API Endpoints
        
        // 1. Get System Report
        app.get("/api/report", ctx -> {
            ctx.result(service.generateSystemReport());
        });

        // 2. Get Waitlisted Patients
        app.get("/api/patients", ctx -> {
            String region = ctx.queryParam("region");
            if (region != null && !region.isEmpty()) {
                ctx.json(service.getPatientsByRegion(region));
            } else {
                ctx.json(service.getPatientsByRegion("All")); // Or a method to pull all, let's just return what we can
            }
        });

        // 3. Register a New Patient
        app.post("/api/patients", ctx -> {
            try {
                Patient newPatient = ctx.bodyAsClass(Patient.class);
                newPatient.setTimeWaitingDays(0);
                service.registerPatientAndWaitlist(newPatient);
                ctx.status(201).result("Patient registered and waitlisted");
            } catch (Exception e) {
                ctx.status(400).result("Error registering patient: " + e.getMessage());
            }
        });
        
        // 4. Update Patient Urgency
        app.put("/api/patients/{id}/urgency", ctx -> {
            try {
                String id = ctx.pathParam("id");
                Map<String, Integer> body = ctx.bodyAsClass(Map.class);
                int score = body.get("score");
                service.updatePatientUrgency(id, score);
                ctx.status(200).result("Urgency updated.");
            } catch (Exception e) {
                ctx.status(400).result("Error updating urgency.");
            }
        });

        // 5. Register Hospital
        app.post("/api/hospitals", ctx -> {
            try {
                Hospital h = ctx.bodyAsClass(Hospital.class);
                service.registerHospital(h);
                ctx.status(201).result("Hospital registered.");
            } catch (Exception e) {
                ctx.status(400).result("Error registering hospital: " + e.getMessage());
            }
        });

        // 6. Register Donor
        app.post("/api/donors", ctx -> {
            try {
                Donor d = ctx.bodyAsClass(Donor.class);
                service.registerDonor(d);
                ctx.status(201).result("Donor registered.");
            } catch (Exception e) {
                ctx.status(400).result("Error: " + e.getMessage());
            }
        });

        // 7. Extract Organ
        app.post("/api/organs", ctx -> {
            try {
                Map<String, String> body = ctx.bodyAsClass(Map.class);
                String type = body.get("type");
                Organ organ;
                String id = body.get("id");
                String donorId = body.get("donorId");
                String originHospitalId = body.get("originHospitalId");
                LocalDateTime now = LocalDateTime.now();

                switch (type.toLowerCase()) {
                    case "heart" -> organ = new Heart(id, donorId, originHospitalId, now);
                    case "liver" -> organ = new Liver(id, donorId, originHospitalId, now);
                    case "kidney" -> organ = new Kidney(id, donorId, originHospitalId, now);
                    default -> throw new IllegalArgumentException("Unknown organ type");
                }
                service.extractOrgan(organ);
                ctx.status(201).result("Organ extracted.");
            } catch (Exception e) {
                ctx.status(400).result("Error: " + e.getMessage());
            }
        });

        // 8. Find Match
        app.post("/api/match", ctx -> {
            try {
                Map<String, String> body = ctx.bodyAsClass(Map.class);
                String type = body.get("type");
                Organ organ;
                String id = body.get("id"); // Temporary pseudo-organ to check match
                LocalDateTime ts = LocalDateTime.parse(body.getOrDefault("extractionTimestamp", LocalDateTime.now().toString()));
                
                switch (type.toLowerCase()) {
                    case "heart" -> organ = new Heart(id, null, null, ts);
                    case "liver" -> organ = new Liver(id, null, null, ts);
                    case "kidney" -> organ = new Kidney(id, null, null, ts);
                    default -> throw new IllegalArgumentException("Unknown organ type");
                }
                Patient match = service.findBestMatch(organ);
                if (match != null) {
                    Hospital mockDest = new Hospital("DEST_DASH", "Dashboard Destination", "N/A", 0, 0, false);
                    TransportTeam team = service.dispatchTransport(organ, mockDest);
                    MatchRecord record = new MatchRecord(
                            "MR-API-" + System.currentTimeMillis(),
                            organ.getId(),
                            match.getId(),
                            team.getId(),
                            LocalDateTime.now(),
                            MatchRecord.Status.IN_TRANSIT
                    );
                    service.completeTransplant(record);
                    
                    // Also fire off a viability check just to use the service programmatically
                    service.calculateOrganViability(organ);

                    ctx.json(match);
                } else {
                    ctx.status(404).result("No match found.");
                }
            } catch (Exception e) {
                ctx.status(400).result("Error: " + e.getMessage());
            }
        });
        
        // 9. Reset System
        app.post("/api/reset", ctx -> {
            try {
                service.resetSystem();
                ctx.status(200).result("System reset.");
            } catch (Exception e) {
                ctx.status(500).result("Error: " + e.getMessage());
            }
        });

        System.out.println("✅ Dashboard UI started on http://localhost:" + port);
    }
}
