package com.transplant;

import com.transplant.model.*;
import com.transplant.repository.*;
import com.transplant.service.TransplantAllocationService;
import org.junit.jupiter.api.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ComprehensiveSystemTest {

    private static final String TEST_DB_FILE = "test_transplant_system.db";
    private static TransplantAllocationService service;
    private static DatabaseConnectionManager dbManager;

    @BeforeAll
    static void setUp() {
        // Force the DB Manager to use a fresh test database
        dbManager = DatabaseConnectionManager.getInstance();
        dbManager.setDatabaseUrl("jdbc:sqlite:" + TEST_DB_FILE);
        
        // Clean out any old test db if it existed and re-initialize
        File file = new File(TEST_DB_FILE);
        if (file.exists()) {
            file.delete();
        }
        
        dbManager.initializeSchema();
        service = new TransplantAllocationService();
    }

    @AfterAll
    static void tearDown() {
        // Clean up the test database file
        File file = new File(TEST_DB_FILE);
        if (file.exists()) {
            file.delete();
        }
    }

    @Test
    @Order(1)
    void testHospitalRegistrationAndCache() {
        Hospital h1 = new Hospital("TEST-H1", "Test General", "North", 45.0, 45.0, true);
        service.registerHospital(h1);

        HospitalDao dao = new HospitalDao();
        assertEquals(1, dao.findAll().size(), "Hospital should be persistent in the database");
        assertEquals("Test General", dao.findAll().get(0).getName(), "The hospital name should match");
        
        // Also verifying it reflects accurately in System Report cache
        assertTrue(service.generateSystemReport().contains("Registered Hospitals: 1"), "Hospital should exist in cache");
    }

    @Test
    @Order(2)
    void testPatientWaitlistAndPriorityQueueLogic() {
        // Registering 3 patients.
        // Patient 1: Med urgency (5), Wait time (10 days)
        Patient p1 = new Patient("P1", "Alice", "O+", "North", "Heart", 5, 10, "TEST-H1");
        // Patient 2: High urgency (9), Wait time (5 days)
        Patient p2 = new Patient("P2", "Bob", "A-", "North", "Kidney", 9, 5, "TEST-H1");
        // Patient 3: Same High urgency (9), Higher Wait time (20 days)
        Patient p3 = new Patient("P3", "Charlie", "B+", "North", "Heart", 9, 20, "TEST-H1");

        service.registerPatientAndWaitlist(p1);
        service.registerPatientAndWaitlist(p2);
        service.registerPatientAndWaitlist(p3);

        PatientDao dao = new PatientDao();
        assertEquals(3, dao.findAll().size(), "All 3 patients should be inserted into DB");

        // Let's create an organ that matches both Alice & Charlie ("Heart").
        // Our Priority Queue rules: Highest Urgency (Charlie=9 vs Alice=5). 
        // If urgency matches, Highest Wait Time (Charlie=20 vs Bob=5, but Bob needs Kidney).
        // D1 has Blood Type O+
        Donor d1 = new Donor("D1", "Test Donor", "O+", "North", "Stroke");
        service.registerDonor(d1);
        
        Organ testHeart = new Heart("ORG-1", "D1", "TEST-H1", LocalDateTime.now());
        
        Patient bestMatch = service.findBestMatch(testHeart);
        
        assertNotNull(bestMatch, "Should find a matching patient");
        assertEquals("P3", bestMatch.getId(), "Charlie should be picked over Alice because of higher urgency");
    }

    @Test
    @Order(3)
    void testUpdatePatientUrgency() {
        // Alice is P1 (Urgency 5). Let's spike her urgency to 10 (Critical)
        service.updatePatientUrgency("P1", 10);

        PatientDao dao = new PatientDao();
        Patient updatedAlice = dao.findAll().stream().filter(p -> p.getId().equals("P1")).findFirst().orElse(null);
        
        assertNotNull(updatedAlice);
        assertEquals(10, updatedAlice.getUrgencyScore(), "Alice's urgency should be updated in DB");
        
        // Because Alice is now a 10, she should beat Charlie (9) if another heart arrives
        Donor d2 = new Donor("D2", "Test Donor 2", "O+", "North", "Stroke");
        service.registerDonor(d2);

        Organ secondHeart = new Heart("ORG-2", "D2", "TEST-H1", LocalDateTime.now());
        Patient newMatch = service.findBestMatch(secondHeart);
        
        assertNotNull(newMatch);
        assertEquals("P1", newMatch.getId(), "Alice should now be prioritized due to the urgency update");
    }

    @Test
    @Order(4)
    void testCompleteTransplantFlowAndTransport() {
        // Registering a Donor and Extracting an Organ to test missing logic
        Donor d1 = new Donor("D1_TEST", "Test Donor", "O+", "North", "Accident");
        service.registerDonor(d1);
        
        Organ organ = new Heart("ORG-3", "D1_TEST", "TEST-H1", LocalDateTime.now().minusHours(2));
        service.extractOrgan(organ);
        
        // Assert Viability Math
        long viability = service.calculateOrganViability(organ);
        assertEquals(4, viability, "Heart standard is 6 hours, subtracted 2 hours should leave 4");

        // Test filtering mechanism
        var northPatients = service.getPatientsByRegion("North");
        assertTrue(northPatients.size() > 0, "Should successfully filter and return patients in North");

        // Dispatch Transport test
        Hospital dest = new Hospital("DEST", "Dest Hosp", "South", 30.0, 30.0, false);
        TransportTeam team = service.dispatchTransport(organ, dest);
        assertNotNull(team, "Should assign a transport team");

        // Complete the transplant for Alice (P1) — she was matched with a Heart in test 3
        MatchRecord mockRecord = new MatchRecord("MATCH-1", "ORG-3", "P1", team.getId(), LocalDateTime.now(), MatchRecord.Status.IN_TRANSIT);
        service.completeTransplant(mockRecord);

        // Verify Delete operation (Alice should be removed from database)
        PatientDao dao = new PatientDao();
        boolean aliceExists = dao.findAll().stream().anyMatch(p -> p.getId().equals("P1"));
        assertFalse(aliceExists, "Alice should be deleted from the system after a successful transplant");
    }

    @Test
    @Order(5)
    void testHaversineAndViabilityRejection() {
        // Create an origin hospital and destination hospital very far away
        Hospital origin = new Hospital("TEST-ORG", "Origin Hosp", "North", 45.0, -75.0, false);
        Hospital destFar = new Hospital("TEST-DEST-FAR", "Far Hosp", "South", 25.0, -80.0, false); // No heliports! Must use ambulance.
        Hospital destClose = new Hospital("TEST-DEST-CLOSE", "Close Hosp", "North", 44.5, -75.0, false); // Close by.

        service.registerHospital(origin);
        service.registerHospital(destFar);
        service.registerHospital(destClose);

        // Register urgent patient far away (Urgency 10)
        Patient farUrgent = new Patient("PFAR", "Far Patient", "AB+", "South", "Heart", 10, 10, "TEST-DEST-FAR");
        // Register less urgent patient close by (Urgency 8)
        Patient closeLessUrgent = new Patient("PCLOSE", "Close Patient", "AB+", "North", "Heart", 8, 10, "TEST-DEST-CLOSE");

        service.registerPatientAndWaitlist(farUrgent);
        service.registerPatientAndWaitlist(closeLessUrgent);

        // Universal Donor
        Donor univDonor = new Donor("DUNIV", "Univ Donor", "O-", "North", "Accident");
        service.registerDonor(univDonor);

        // A Heart has 6 hours of viability.
        Organ testHeart = new Heart("ORG-4", "DUNIV", "TEST-ORG", LocalDateTime.now());

        // The far urgent patient should be skipped because the Ambulance (90km/h) for ~2200km takes >24 hours, exceeding 6 hour limit.
        // The close patient (approx 50km) should take < 1 hour, so they receive it despite lower urgency.
        Patient match = service.findBestMatch(testHeart);
        assertNotNull(match);
        assertEquals("PCLOSE", match.getId(), "Close patient selected because Far patient transport time exceeded viability.");
    }

    @Test
    @Order(6)
    void testBloodTypeRejection() {
        // Donor is A+
        Donor donorA = new Donor("DA_PLUS", "A Plus Donor", "A+", "North", "Accident");
        service.registerDonor(donorA);

        // Blood-COMPATIBLE patient (A+) — A+ donor can donate to A+ recipient
        Patient compatiblePatient = new Patient("P_APLUS", "Compatible A+ Patient", "A+", "North", "Heart", 8, 5, "TEST-H1");
        service.registerPatientAndWaitlist(compatiblePatient);

        // Blood-INCOMPATIBLE patient (B-) — A+ donor cannot donate to B- recipient (ABO mismatch)
        Patient patientBMinus = new Patient("PB_MINUS", "B Minus Patient", "B-", "North", "Heart", 10, 10, "TEST-H1");
        service.registerPatientAndWaitlist(patientBMinus);

        // PB_MINUS (urgency 10) is polled first but is blood-incompatible and skipped.
        // P_APLUS (urgency 8) is blood-compatible and receives the organ.
        Organ org5 = new Heart("ORG-5", "DA_PLUS", "TEST-H1", LocalDateTime.now());
        Patient match = service.findBestMatch(org5);
        assertNotNull(match, "A blood-compatible A+ patient should be matched");
        assertEquals("P_APLUS", match.getId(), "A+ donor should match the A+ recipient and skip the blood-incompatible B- patient");

        // With the compatible patient now matched, only blood-incompatible patients remain for this organ type.
        // A second A+ heart should find no viable match.
        Organ org6 = new Heart("ORG-6", "DA_PLUS", "TEST-H1", LocalDateTime.now());
        Patient noMatch = service.findBestMatch(org6);
        assertNull(noMatch, "No match should be found: all remaining heart patients are blood-incompatible with an A+ donor");
    }

    @Test
    @Order(7)
    void testAuditLoggerOutputs() {
        // Verify the CSV was created and written to
        File auditFile = new File("audit.csv");
        assertTrue(auditFile.exists(), "Audit file should exist");
        assertTrue(auditFile.length() > 0, "Audit file should have contents");
    }
}
