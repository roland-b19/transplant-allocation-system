package com.transplant.service;

import com.transplant.model.*;
import com.transplant.repository.*;
import com.transplant.util.AuditLogger;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TransplantAllocationService {
    private final PriorityQueue<Patient> waitlist;
    private final HashMap<String, Hospital> hospitalCache;

    private final HospitalDao hospitalDao;
    private final PatientDao patientDao;
    private final DonorDao donorDao;
    private final OrganDao organDao;
    private final AuditLogger auditLogger;

    public TransplantAllocationService() {
        this(new HospitalDao(), new PatientDao(), new DonorDao(), new OrganDao());
    }

    @Autowired
    public TransplantAllocationService(HospitalDao hospitalDao, PatientDao patientDao,
                                       DonorDao donorDao, OrganDao organDao) {
        this.waitlist = new PriorityQueue<>();
        this.hospitalCache = new HashMap<>();

        this.hospitalDao = hospitalDao;
        this.patientDao = patientDao;
        this.donorDao = donorDao;
        this.organDao = organDao;
        this.auditLogger = AuditLogger.getInstance();
        
        loadInitialData();
    }

    private void loadInitialData() {
        // Load hospitals into cache
        List<Hospital> hospitals = hospitalDao.findAll();
        for (Hospital h : hospitals) {
            hospitalCache.put(h.getId(), h);
        }
        
        // Load patients into waitlist
        List<Patient> patients = patientDao.findAll();
        waitlist.addAll(patients);
    }

    public void resetSystem() {
        waitlist.clear();
        hospitalCache.clear();
        DatabaseConnectionManager.getInstance().resetDatabase();
        auditLogger.logAction("System Reset");
    }

    // 1. registerHospital
    public void registerHospital(Hospital hospital) {
        hospitalDao.insert(hospital);
        hospitalCache.put(hospital.getId(), hospital);
        auditLogger.logAction("Registered Hospital: " + hospital.getName());
    }

    // 2. registerPatientAndWaitlist
    public void registerPatientAndWaitlist(Patient patient) {
        patientDao.insert(patient);
        waitlist.add(patient);
        auditLogger.logAction("Registered Patient and added to waitlist: " + patient.getName());
    }

    // 3. registerDonor
    public void registerDonor(Donor donor) {
        donorDao.insert(donor);
        auditLogger.logAction("Registered Donor: " + donor.getName());
    }

    // 4. extractOrgan
    public void extractOrgan(Organ organ) {
        organDao.insert(organ);
        auditLogger.logAction("Extracted Organ: " + organ.getClass().getSimpleName() + " from Donor ID: " + organ.getDonorId());
    }

    public Optional<Organ> findOrgan(String organId) {
        return organDao.findAll().stream()
                .filter(o -> o.getId().equals(organId))
                .findFirst();
    }

    public List<Patient> getWaitlist() {
        return waitlist.stream().sorted().collect(Collectors.toList());
    }

    // 5. findBestMatch
    public Patient findBestMatch(Organ organ) {
        List<Patient> tempHolding = new ArrayList<>();
        Patient bestMatch = null;

        Donor donor = donorDao.findAll().stream()
                .filter(d -> d.getId().equals(organ.getDonorId()))
                .findFirst()
                .orElse(null);
                
        Hospital originHospital = hospitalCache.get(organ.getOriginHospitalId());
        
        if (donor == null || originHospital == null) {
            auditLogger.logAction("Error: Origin Hospital or Donor not found for Organ " + organ.getId());
            return null;
        }

        while (!waitlist.isEmpty()) {
            Patient candidate = waitlist.poll();
            
            boolean typeMatches = candidate.getRequiredOrganType().equalsIgnoreCase(organ.getClass().getSimpleName());
            if (!typeMatches) {
                tempHolding.add(candidate);
                continue;
            }

            boolean bloodCompatible = isBloodTypeCompatible(donor.getBloodType(), candidate.getBloodType());
            if (!bloodCompatible) {
                tempHolding.add(candidate);
                continue;
            }

            Hospital destHospital = hospitalCache.get(candidate.getHospitalId());
            if (destHospital == null) {
                tempHolding.add(candidate);
                continue;
            }

            double distance = calculateDistance(originHospital.getLatitude(), originHospital.getLongitude(), destHospital.getLatitude(), destHospital.getLongitude());
            double speed = 90.0; // AMBULANCE speed km/h
            if (distance > 100 && originHospital.isHasHeliport() && destHospital.isHasHeliport()) {
                speed = 250.0; // HELICOPTER speed
            }

            double transportTimeHours = distance / speed;
            long remainingViability = calculateOrganViability(organ);

            if (transportTimeHours < remainingViability) {
                bestMatch = candidate;
                break;
            } else {
                auditLogger.logAction("Patient " + candidate.getId() + " skipped due to transport time (" + String.format("%.1f", transportTimeHours) + "h) exceeding viability (" + remainingViability + "h)");
                tempHolding.add(candidate);
            }
        }

        // Put back the ones that didn't match
        waitlist.addAll(tempHolding);

        if (bestMatch != null) {
            auditLogger.logAction("Found Best Match for Organ " + organ.getId() + " -> Patient: " + bestMatch.getId());
        } else {
            auditLogger.logAction("No Match Found for Organ " + organ.getId());
        }

        return bestMatch;
    }

    // 6. dispatchTransport
    public TransportTeam dispatchTransport(Organ organ, Hospital destination) {
        Hospital origin = hospitalCache.get(organ.getOriginHospitalId());
        TransportTeam.Type type = TransportTeam.Type.AMBULANCE;
        
        if (origin != null && destination != null) {
            double distance = calculateDistance(origin.getLatitude(), origin.getLongitude(), destination.getLatitude(), destination.getLongitude());
            if (distance > 100 && origin.isHasHeliport() && destination.isHasHeliport()) {
                type = TransportTeam.Type.HELICOPTER;
            }
        }

        TransportTeam team = new TransportTeam(UUID.randomUUID().toString().substring(0,8), type, false, destination.getRegion());
        auditLogger.logAction("Dispatched " + type + " Transport " + team.getId() + " to " + destination.getName() + " for Organ " + organ.getId());
        return team;
    }

    // 7. completeTransplant
    public void completeTransplant(MatchRecord record) {
        record.setStatus(MatchRecord.Status.SUCCESS);
        patientDao.delete(record.getPatientId());
        organDao.delete(record.getOrganId());
        auditLogger.logAction("Completed Transplant Record: " + record.getId());
    }

    // 8. calculateOrganViability
    public long calculateOrganViability(Organ organ) {
        long hoursPassed = ChronoUnit.HOURS.between(organ.getExtractionTimestamp(), LocalDateTime.now());
        long remaining = organ.getViabilityHours() - hoursPassed;
        auditLogger.logAction("Calculated Viability for Organ " + organ.getId() + " -> Remaining Hours: " + remaining);
        return Math.max(0, remaining);
    }

    // 9. getPatientsByRegion
    public List<Patient> getPatientsByRegion(String region) {
        auditLogger.logAction("Queried Patients for Region: " + region);
        return waitlist.stream()
                .filter(p -> p.getRegion().equalsIgnoreCase(region))
                .collect(Collectors.toList());
    }

    // 10. generateSystemReport
    public String generateSystemReport() {
        auditLogger.logAction("Generated System Report");
        return String.format(
            "System Report%n" +
            "-------------%n" +
            "Active Waitlist Size: %d%n" +
            "Registered Hospitals: %d%n",
            waitlist.size(),
            hospitalCache.size()
        );
    }

    // 11. updatePatientUrgency
    public void updatePatientUrgency(String patientId, int newUrgencyScore) {
        // Find patient in waitlist
        Patient target = waitlist.stream()
                .filter(p -> p.getId().equals(patientId))
                .findFirst()
                .orElse(null);

        if (target != null) {
            // PriorityQueue needs to re-sort, so we remove and re-insert
            waitlist.remove(target);
            target.setUrgencyScore(newUrgencyScore);
            waitlist.add(target);
            
            // Persist the update
            patientDao.update(target);
            auditLogger.logAction("Updated Urgency Score for Patient: " + target.getName() + " to " + newUrgencyScore);
        } else {
            auditLogger.logAction("Failed to update: Patient " + patientId + " not found.");
        }
    }

    // Helper: Universal Blood Type logic
    private boolean isBloodTypeCompatible(String donorType, String patientType) {
        if (donorType.equals("O-")) return true;
        if (patientType.equals("AB+")) return true;
        
        boolean donorRh = donorType.endsWith("+");
        boolean patientRh = patientType.endsWith("+");
        if (donorRh && !patientRh) return false;

        String dType = donorType.substring(0, donorType.length() - 1);
        String pType = patientType.substring(0, patientType.length() - 1);

        if (dType.equals("O")) return true;
        if (dType.equals(pType)) return true;
        if (dType.equals("A") && pType.equals("AB")) return true;
        if (dType.equals("B") && pType.equals("AB")) return true;

        return false;
    }

    // Helper: Haversine Distance (in km)
    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // Radius of the earth in km
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
