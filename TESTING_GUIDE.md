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
- **Blood Type Compatibility (Positive + Negative)**: Verifying that an `A+` donor matches an `A+` recipient and skips a blood-incompatible `B-` patient, then confirms no match is found when only incompatible patients remain.
- **Geographic Distance Viability Rejection (Haversine)**: Verifying that `Ambulance` deployment (90 km/h) for long distances (>2000 km) will exceed the Organ's viability (e.g. 6 hour heart) and skip the highest urgency patient.
- Dynamic updates reflecting in caches and waitlists seamlessly.

---

## Roadmap: Manual Scenario Verification

Before beginning manual tests, **initialize the system with Mock Data**.
- In CLI: Select `Option 8`.
- In Web Dashboard: Use the CLI to load mock data first (`Option 8`), then switch to Web mode, or manually register hospitals and patients via the Dashboard forms.

The mock dataset contains:

| ID | Hospital | Region | Heliport |
|----|----------|--------|----------|
| H001 | Central General | North | ✅ Yes |
| H002 | Westside Memorial | West | ✅ Yes |
| H003 | St. Jude | South | ❌ No |
| H004 | Mayo Clinic | Midwest | ✅ Yes |
| H005 | Johns Hopkins | East | ❌ No |

| ID | Patient | Blood Type | Region | Needs | Urgency | Wait Days | Hospital |
|----|---------|-----------|--------|-------|---------|-----------|----------|
| P001 | Alice Smith | O+ | North | Heart | 9 | 45 | H001 |
| P002 | Bob Johnson | A- | East | Kidney | 7 | 120 | H005 |
| P003 | Charlie Davis | B+ | West | Heart | 10 | 5 | H002 |
| P004 | David Lee | AB+ | South | Liver | 8 | 30 | H003 |
| P005 | Emma Stone | O- | Midwest | Heart | 6 | 150 | H004 |
| P006 | Frank Wright | A+ | East | Kidney | 9 | 80 | H005 |
| P007 | Grace Hopper | B- | North | Liver | 10 | 10 | H001 |

### Scenario 1: Blood Type Compatibility Constraint
**Goal**: Ensure blood types are correctly enforced — an `O+` donor can give to `O+` and `B+` recipients but **not** to `O-` (positive Rh cannot donate to negative Rh).

* **CLI Roadmap**:
  1. Load mock data (Option 8), then select Option 3 to register a new Donor.
  2. Enter blood type `O+`. Set origin hospital to `H002` (Westside Memorial, West).
  3. Extract a `Heart`.
  4. **Expected**: Charlie Davis (`B+`, urgency 10, at H002) is matched — he is blood-compatible and at the same hospital (zero transport time).
  5. Alice Smith (`O+`, urgency 9, at H001) would also be compatible but is further away and lower urgency — she is skipped.
  6. Emma Stone (`O-`, urgency 6, at H004) is **rejected** — an `O+` donor cannot donate to an `O-` recipient (Rh mismatch).
  7. To observe a full rejection: register a new Donor with blood type `A+` and extract a Heart from `H001`. None of the Heart patients (Alice `O+`, Charlie `B+`, Emma `O-`) are `A` or `AB` type — the system returns **No match found**.
* **Dashboard Roadmap**:
  1. On the Donors/Organs tab, register a Donor with blood type `O+`.
  2. Extract a Heart with origin hospital `H002`.
  3. The match result should display Charlie Davis as the recipient.
  4. Repeat with blood type `A+` and observe no match is returned.

### Scenario 2: Priority Queue Integrity
**Goal**: Test that Urgency Score is the primary sort key, and when two patients tie on urgency, the one with more Wait Days is selected first.

* **CLI Roadmap**:
  1. Load mock data (Option 8).
  2. Update Emma Stone's urgency (`P005`, currently `6`) to `10` via Option 4.
  3. She now ties with Charlie Davis (`P003`, urgency `10`, 5 wait days) on urgency. Emma has `150` wait days — the tiebreaker goes to Emma.
  4. Note: Grace Hopper (`P007`, urgency `10`) needs a **Liver**, not a Heart, so she does not compete here.
  5. Register a new Donor with blood type `O-` (universal donor) and extract a `Heart` from `H004` (Mayo Clinic — Emma's hospital).
  6. **Expected**: Emma Stone is matched first. Distance from H004 to H004 is zero, transport time is instant, and her 150 wait days beats Charlie's 5.
  7. To confirm Charlie is next in line: register a second `O-` donor and extract another Heart from `H004`. Charlie Davis (urgency `10`, now the longest-waiting Heart patient) should be selected.
* **Dashboard Roadmap**:
  1. Use the Patients tab to update `P005` (Emma Stone) urgency to `10`.
  2. Register an `O-` donor and extract a Heart from `H004`.
  3. Observe the match result selecting Emma Stone over Charlie Davis despite Charlie being registered earlier.

### Scenario 3: Transport Modality & Viability Triage (Helicopter vs Ambulance)
**Goal**: Verify that physical distance, heliport availability, and vehicle speed combine to determine whether an organ arrives within its viability window.

* **CLI Roadmap — Ambulance failure (no heliport at destination)**:
  1. Load mock data (Option 8).
  2. Register a new patient `PAT_SOUTH` at Hospital `H003` (St. Jude, South — **no heliport**). Blood type `O+`, needs `Heart`, urgency `10`.
  3. Register a new Donor with blood type `O+` and extract a `Heart` at origin hospital `H001` (Central General, North — **has heliport**).
  4. H001 → H003 distance is approximately **1,532 km**. Because H003 has no heliport, both heliport conditions are not met — mode falls back to **Ambulance** (90 km/h).
  5. Transport time: `1532 / 90 ≈ 17 hours` — exceeds the Heart's 6-hour viability limit.
  6. **Expected**: `PAT_SOUTH` is skipped with a viability rejection log. Alice Smith (`O+`, urgency 9, at H001) should be matched instead since she is at the origin hospital (distance 0).

* **CLI Roadmap — Helicopter success (both heliports present)**:
  1. Register a new patient `PAT_MIDWEST` at Hospital `H004` (Mayo Clinic, Midwest — **has heliport**). Blood type `O+`, needs `Heart`, urgency `10`.
  2. Register an `O+` donor and extract a `Heart` at `H001` (has heliport).
  3. H001 → H004 distance is approximately **1,270 km**. Both hospitals have heliports and distance > 100 km → mode upgrades to **Helicopter** (250 km/h).
  4. Transport time: `1270 / 250 ≈ 5.1 hours` — within the 6-hour viability window.
  5. **Expected**: `PAT_MIDWEST` is successfully matched and transport is dispatched.

* **Dashboard Roadmap**:
  1. On the Hospitals tab, register a hospital at `Lat: 35.14, Lon: -90.04` with `Has Heliport: false` (mirroring H003).
  2. Waitlist a patient there needing a Heart with urgency `10`.
  3. On the Donors/Organs tab, register an `O+` donor and extract a Heart from `H001`.
  4. Observe the server response — the distant patient is skipped and the audit log records the viability rejection reason.

### Scenario 4: Form Input Validation
**Goal**: To prevent data corruption, verify the UI stops bad data before reaching the backend DB.

* **CLI and Dashboard**:
  1. Attempt to Register a Patient with Urgency Score = `15` or Wait Days = `-1`.
  2. Attempt to Register a Hospital with Latitude = `100.0`.
  3. Action should fail and throw an `IllegalArgumentException` caught smoothly by our try/catch routers, returning `Validation Error` gracefully instead of stopping the runtime server.