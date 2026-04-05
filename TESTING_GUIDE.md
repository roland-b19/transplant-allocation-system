# Transplant Allocation System Testing Guide

This guide provides a roadmap for testing all functionalities and real-world scenarios built into the Transplant Allocation System across both the Command Line Interface (CLI) and the Web Dashboard.

## Automated Testing Suite (JUnit & Maven)
The core business logic, validations, database bindings, and priority heuristics are fully protected by `ComprehensiveSystemTest.java`. 

Run the automated tests using:
```bash
mvn clean test
```
The suite explicitly tests:
- Database persistency and schema limits
- The Priority Queue logic (Urgency + Wait Days sorting)
- **Universal Blood Compatibility Rejection**: Verifying that `A+` organs are rejected by `B-` patients.
- **Geographic Distance Viability Rejection (Haversine)**: Verifying that `Ambulance` deployment (90 km/h) for long distances (>2000 km) will exceed the Organ's viability (e.g. 6 hour heart) and skip the highest urgency patient.
- Dynamic updates reflecting in caches and waitlists seamlessly.

---

## Roadmap: Manual Scenario Verification

Before beginning manual tests, **initialize the system with Mock Data**. 
- In CLI: Select `Option 8`.
- In Web Dashboard: The Mock data is loaded automatically onto the serverside, but if you wipe it, you can reset the system.

### Scenario 1: Blood Type Compatibility Constraint
**Goal**: Ensure blood types are correctly matched (`O-` donor gives to anyone, `A-` donor gives only to `A` and `AB` variants).

* **CLI Roadmap**:
  1. Add a Donor with blood type `A-`.
  2. Extract an Organ. Provide Origin Hospital `H001` (Central General).
  3. Observe the output logs: the system should select Bob Johnson (`A-`) or Frank Wright (`A+`) instead of Alice Smith (`O+`), even if Alice has a higher urgency!
* **Dashboard Roadmap**:
  1. Go to "Available Organs".
  2. Click "Register Donor & Extract Organ".
  3. Fill the Donor details with an `A-` blood type. Set Origin to an existant hospital ID.
  4. Notice the Match result popup highlights only compatibile patients.

### Scenario 2: Priority Queue Integrity
**Goal**: Test that Urgency Score acts correctly, and if two people tie on Urgency, the tiebreaker is Time Wait Days.

* **CLI Roadmap**:
  1. Update Emma Stone's Urgency (`P005` currently Urgency `6`) to Urgency `10` via Option 4.
  2. She now ties with Charlie Davis (`P003`) and Grace Hopper (`P007`).
  3. However, Emma has `150` Wait days vs Grace's `10`.
  4. Extract a Heart from an `O-` universal donor near Emma's hospital (`H004`).
  5. The system must allocate the Heart to Emma Stone first.
* **Dashboard Roadmap**: 
  1. Use Postman or the Web interface to Waitlist a new Patient with identical traits as a mock patient, but with `Wait Days = 1000`.
  2. Register a corresponding compatible Donor.
  3. Observe the Match results selecting your new patient.

### Scenario 3: Transport Modality & Viability Triage (Helicopter vs Ambulance)
**Goal**: Verify that physical distance, vehicle speeds, and heliport capabilities dictate success boundaries.

* **CLI Roadmap**:
  1. Create a Custom Patient `PAT_SOUTH` at Hospital `H003` (South, `hasHeliport: false`). Give them Urgency `10`. They need a Heart (6 hour limit).
  2. Create a Custom Donor and extract a Heart at Origin Hospital `H001` (North, `hasHeliport: true`).
  3. Distance is approx 1,500km. Because Dest lacks a heliport, mode drops to **Ambulance**. Time: `~16 hours`.
  4. **The match SHOULD FAIL/SKIP the `PAT_SOUTH` patient** and alert in logs because 16 hours > 6 hours.
  5. Now register an origin Hospital with a Heliport near `H001` and run the simulation against an `H001` patient. Distance >100km, both possess Heliports: Mode upgrades to **Helicopter** and time collapses to `~6 hours`.
  6. The system will successfully match this second patient.
* **Dashboard Roadmap**:
  1. Register a new Hospital with extremely divergent coordinates `Lat: 80, Lon: -150` and `Has Heliport` UNCHECKED.
  2. Waitlist a user there for a Heart.
  3. Register another Hospital at `Lat: 0, Lon: 0` and extract an Organ.
  4. Review the `/logs` terminal outputs or Server responses. Note the exact calculation logs skipping the distant patient due to an Ambulance time-exceed limit.  

### Scenario 4: Form Input Validation
**Goal**: To prevent data corruption, verify the UI stops bad data before reaching the backend DB.

* **CLI and Dashboard**:
  1. Attempt to Register a Patient with Urgency Score = `15` or Wait Days = `-1`.
  2. Attempt to Register a Hospital with Latitude = `100.0`.
  3. Action should fail and throw an `IllegalArgumentException` caught smoothly by our try/catch routers, returning `Validation Error` gracefully instead of stopping the runtime server.