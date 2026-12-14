package com.transplant.cli;

import com.transplant.TransplantApplication;
import com.transplant.model.*;
import com.transplant.repository.DatabaseConnectionManager;
import com.transplant.service.TransplantAllocationService;
import org.springframework.boot.SpringApplication;

import java.time.LocalDateTime;
import java.util.Scanner;

public class Main {
    private static TransplantAllocationService service;
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("Select Run Mode:");
        System.out.println("1. Command Line Interface (CLI)");
        System.out.println("2. Web Dashboard UI (Browser)");
        System.out.print("Choice: ");
        String mode = scanner.nextLine().trim();

        if ("2".equals(mode)) {
            System.out.println("Starting Enterprise Web Dashboard...");
            SpringApplication.run(TransplantApplication.class, args);
            System.out.println("Open http://localhost:8080 in your browser to interact safely.");
            return; // Exit CLI main loop if running Dashboard
        }

        System.out.println("Initializing Database...");
        DatabaseConnectionManager.getInstance().initializeSchema();
        service = new TransplantAllocationService();

        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> registerHospital();
                case "2" -> registerPatient();
                case "3" -> registerDonorAndExtractOrgan();
                case "4" -> updatePatientUrgency();
                case "5" -> generateReport();
                case "6" -> filterPatientsByRegion();
                case "7" -> checkOrganViability();
                case "8" -> initializeMockData();
                case "9" -> {
                    service.resetSystem();
                    System.out.println("System Database Reset Successfully.");
                }
                case "10" -> extractOrganFromExistingDonor();
                case "11" -> {
                    System.out.println("Exiting System. Goodbye.");
                    running = false;
                }
                default -> System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n=========================================");
        System.out.println(" Country-Wide Transplant Allocation System");
        System.out.println("=========================================");
        System.out.println("1. Register a Hospital");
        System.out.println("2. Register a Patient (Waitlist)");
        System.out.println("3. Register Donor & Find Match");
        System.out.println("4. Update Patient Urgency Score");
        System.out.println("5. System Report");
        System.out.println("6. View Patients By Region");
        System.out.println("7. Calculate Organ Viability Override");
        System.out.println("8. Initialize Mock Data (Testing)");
        System.out.println("9. Reset Database");
        System.out.println("10. Extract Organ (Existing Donor)");
        System.out.println("11. Exit");
        System.out.print("Select an option: ");
    }

    private static void registerHospital() {
        try {
            System.out.print("Enter Hospital ID: ");
            String id = scanner.nextLine();
            System.out.print("Enter Hospital Name: ");
            String name = scanner.nextLine();
            System.out.print("Enter Region: ");
            String region = scanner.nextLine();
            System.out.print("Enter Latitude: ");
            double lat = Double.parseDouble(scanner.nextLine());
            System.out.print("Enter Longitude: ");
            double lon = Double.parseDouble(scanner.nextLine());
            System.out.print("Has Heliport (true/false): ");
            boolean hasHeliport = Boolean.parseBoolean(scanner.nextLine());

            Hospital hospital = new Hospital(id, name, region, lat, lon, hasHeliport);
            service.registerHospital(hospital);
            System.out.println("Hospital registered successfully!");
        } catch (IllegalArgumentException e) {
            System.out.println("Validation Error: " + e.getMessage());
        }
    }

    private static void registerPatient() {
        try {
            System.out.print("Enter Patient ID: ");
            String id = scanner.nextLine();
            System.out.print("Enter Patient Name: ");
            String name = scanner.nextLine();
            System.out.print("Enter Blood Type: ");
            String bloodType = scanner.nextLine();
            System.out.print("Enter Region: ");
            String region = scanner.nextLine();
            System.out.print("Enter Required Organ (Heart/Kidney/Liver): ");
            String organ = scanner.nextLine();
            System.out.print("Enter Urgency Score (1-10): ");
            int urgency = Integer.parseInt(scanner.nextLine());
            System.out.print("Enter Days Waiting: ");
            int days = Integer.parseInt(scanner.nextLine());
            System.out.print("Enter Treating Hospital ID: ");
            String hospitalId = scanner.nextLine();

            Patient patient = new Patient(id, name, bloodType, region, organ, urgency, days, hospitalId);
            service.registerPatientAndWaitlist(patient);
            System.out.println("Patient waitlisted successfully!");
        } catch (IllegalArgumentException e) {
            System.out.println("Validation Error: " + e.getMessage());
        }
    }

    private static void registerDonorAndExtractOrgan() {
        try {
            System.out.print("Enter Donor ID: ");
            String id = scanner.nextLine();
            System.out.print("Enter Donor Name: ");
            String name = scanner.nextLine();
            System.out.print("Enter Blood Type: ");
            String blood = scanner.nextLine();
            System.out.print("Enter Region: ");
            String region = scanner.nextLine();
            System.out.print("Enter Cause of Death: ");
            String cause = scanner.nextLine();

            Donor donor = new Donor(id, name, blood, region, cause);
            service.registerDonor(donor);
            
            extractOrganLogic(id);
        } catch (IllegalArgumentException e) {
            System.out.println("Validation Error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("System Error: Donor registration failed or was rejected.");
        }
    }

    private static void extractOrganFromExistingDonor() {
        System.out.print("Enter Existing Donor ID: ");
        String id = scanner.nextLine();
        extractOrganLogic(id);
    }

    private static void extractOrganLogic(String donorId) {
        System.out.print("Enter Extracted Organ (Heart/Kidney/Liver): ");
        String organType = scanner.nextLine();
        
        System.out.print("Enter Origin Hospital ID: ");
        String originHospitalId = scanner.nextLine();

        try {
            Organ organ;
            String organId = "ORG-" + System.currentTimeMillis();
            if (organType.equalsIgnoreCase("Heart")) {
                organ = new Heart(organId, donorId, originHospitalId, LocalDateTime.now());
            } else if (organType.equalsIgnoreCase("Liver")) {
                organ = new Liver(organId, donorId, originHospitalId, LocalDateTime.now());
            } else {
                organ = new Kidney(organId, donorId, originHospitalId, LocalDateTime.now());
            }
            
            service.extractOrgan(organ);
            System.out.println("Organ extracted! Searching for match...");

            Patient match = service.findBestMatch(organ);
            if (match != null) {
                System.out.println(">>> MATCH FOUND: " + match.getName() + " (Urgency: " + match.getUrgencyScore() + ")");
                Hospital mockDest = new Hospital("DEST-1", "Destination Hospital", match.getRegion(), 0, 0, false);
                service.dispatchTransport(organ, mockDest);
                
                MatchRecord record = new MatchRecord(
                        "MATCH-" + System.currentTimeMillis(), organ.getId(), match.getId(), "TEAM-1", LocalDateTime.now(), MatchRecord.Status.IN_TRANSIT
                );
                service.completeTransplant(record);
                System.out.println(">>> Transplant Sequence Completed Successfully.");
            } else {
                System.out.println(">>> No suitable match found on the waitlist at this time.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Validation Error: " + e.getMessage());
        }
    }

    private static void updatePatientUrgency() {
        System.out.print("Enter Patient ID to update: ");
        String id = scanner.nextLine();
        System.out.print("Enter New Urgency Score (1-10): ");
        int newUrgency = Integer.parseInt(scanner.nextLine());
        service.updatePatientUrgency(id, newUrgency);
        System.out.println("Patient urgency updated successfully (if patient was found).");
    }

    private static void generateReport() {
        System.out.println("\n" + service.generateSystemReport());
    }

    private static void filterPatientsByRegion() {
        System.out.print("Enter Region to filter by: ");
        String region = scanner.nextLine();
        var patients = service.getPatientsByRegion(region);
        if(patients.isEmpty()) {
            System.out.println("No patients found in region " + region);
        } else {
            System.out.println("--- Patients in " + region + " ---");
            for(Patient p : patients) {
                System.out.println(p.getId() + " | " + p.getName() + " | Needs: " + p.getRequiredOrganType() + " | Urgency: " + p.getUrgencyScore());
            }
        }
    }

    private static void checkOrganViability() {
        System.out.print("Enter Organ Type to simulate (Heart/Liver/Kidney): ");
        String type = scanner.nextLine();
        System.out.print("Enter past extraction hours (to simulate delay): ");
        int hours = Integer.parseInt(scanner.nextLine());
        Organ organ;
        LocalDateTime simulatedTime = LocalDateTime.now().minusHours(hours);
        switch (type.toLowerCase()) {
            case "heart" -> organ = new Heart("TEST", "D1", "H1", simulatedTime);
            case "liver" -> organ = new Liver("TEST", "D1", "H1", simulatedTime);
            case "kidney" -> organ = new Kidney("TEST", "D1", "H1", simulatedTime);
            default -> {
                System.out.println("Unknown organ type.");
                return;
            }
        }
        long remaining = service.calculateOrganViability(organ);
        System.out.println(">>> Simulated Organ Viability Remaining: " + remaining + " hours.");
    }

    private static void initializeMockData() {
        System.out.println("Initializing Mock Data...");
        
        service.registerHospital(new Hospital("H001", "Central General", "North", 40.71, -74.00, true));
        service.registerHospital(new Hospital("H002", "Westside Memorial", "West", 34.05, -118.24, true));
        service.registerHospital(new Hospital("H003", "St. Jude", "South", 35.14, -90.04, false));
        service.registerHospital(new Hospital("H004", "Mayo Clinic", "Midwest", 44.02, -92.46, true));
        service.registerHospital(new Hospital("H005", "Johns Hopkins", "East", 39.29, -76.59, false));

        service.registerPatientAndWaitlist(new Patient("P001", "Alice Smith", "O+", "North", "Heart", 9, 45, "H001"));
        service.registerPatientAndWaitlist(new Patient("P002", "Bob Johnson", "A-", "East", "Kidney", 7, 120, "H005"));
        service.registerPatientAndWaitlist(new Patient("P003", "Charlie Davis", "B+", "West", "Heart", 10, 5, "H002"));
        service.registerPatientAndWaitlist(new Patient("P004", "David Lee", "AB+", "South", "Liver", 8, 30, "H003"));
        service.registerPatientAndWaitlist(new Patient("P005", "Emma Stone", "O-", "Midwest", "Heart", 6, 150, "H004"));
        service.registerPatientAndWaitlist(new Patient("P006", "Frank Wright", "A+", "East", "Kidney", 9, 80, "H005"));
        service.registerPatientAndWaitlist(new Patient("P007", "Grace Hopper", "B-", "North", "Liver", 10, 10, "H001"));
        
        System.out.println("Mock Data loaded!");
    }
}
