package com.transplant.api;

import com.transplant.model.*;
import com.transplant.service.TransplantAllocationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final TransplantAllocationService service;

    public DashboardController(TransplantAllocationService service) {
        this.service = service;
    }

    record UrgencyRequest(Integer score) {}
    record OrganRequest(String id, String type, String donorId, String originHospitalId) {}
    record MatchRequest(String id) {}

    @GetMapping("/report")
    public String report() {
        return service.generateSystemReport();
    }

    @GetMapping("/patients")
    public List<Patient> patients(@RequestParam(required = false) String region) {
        if (region == null || region.isBlank()) {
            return service.getWaitlist();
        }
        return service.getPatientsByRegion(region);
    }

    @PostMapping("/patients")
    public ResponseEntity<String> registerPatient(@RequestBody Patient patient) {
        patient.setTimeWaitingDays(0);
        service.registerPatientAndWaitlist(patient);
        return created("Patient registered and waitlisted");
    }

    @PutMapping("/patients/{id}/urgency")
    public String updateUrgency(@PathVariable String id, @RequestBody UrgencyRequest request) {
        if (request.score() == null) {
            throw new IllegalArgumentException("Urgency score is required");
        }
        service.updatePatientUrgency(id, request.score());
        return "Urgency updated.";
    }

    @PostMapping("/hospitals")
    public ResponseEntity<String> registerHospital(@RequestBody Hospital hospital) {
        service.registerHospital(hospital);
        return created("Hospital registered.");
    }

    @PostMapping("/donors")
    public ResponseEntity<String> registerDonor(@RequestBody Donor donor) {
        service.registerDonor(donor);
        return created("Donor registered.");
    }

    @PostMapping("/organs")
    public ResponseEntity<String> extractOrgan(@RequestBody OrganRequest request) {
        service.extractOrgan(toOrgan(request));
        return created("Organ extracted.");
    }

    @PostMapping("/match")
    public ResponseEntity<?> match(@RequestBody MatchRequest request) {
        Organ organ = service.findOrgan(request.id())
                .orElseThrow(() -> new IllegalArgumentException("No extracted organ with ID " + request.id()));

        Patient match = service.findBestMatch(organ);
        if (match == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No match found.");
        }

        Hospital destination = new Hospital("DEST_DASH", "Dashboard Destination", "N/A", 0, 0, false);
        TransportTeam team = service.dispatchTransport(organ, destination);
        service.completeTransplant(new MatchRecord(
                "MR-API-" + System.currentTimeMillis(),
                organ.getId(),
                match.getId(),
                team.getId(),
                LocalDateTime.now(),
                MatchRecord.Status.IN_TRANSIT));
        return ResponseEntity.ok(match);
    }

    @PostMapping("/reset")
    public String reset() {
        service.resetSystem();
        return "System reset.";
    }

    private static Organ toOrgan(OrganRequest request) {
        if (request.type() == null) {
            throw new IllegalArgumentException("Organ type is required");
        }
        LocalDateTime now = LocalDateTime.now();
        String id = request.id();
        String donorId = request.donorId();
        String hospitalId = request.originHospitalId();
        return switch (request.type().toLowerCase()) {
            case "heart" -> new Heart(id, donorId, hospitalId, now);
            case "liver" -> new Liver(id, donorId, hospitalId, now);
            case "kidney" -> new Kidney(id, donorId, hospitalId, now);
            default -> throw new IllegalArgumentException("Unknown organ type");
        };
    }

    private static ResponseEntity<String> created(String message) {
        return ResponseEntity.status(HttpStatus.CREATED).body(message);
    }
}
