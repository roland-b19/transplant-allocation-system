# Transplant Allocation System

A sophisticated, Java-based real-time coordination software designed to match organ donors with waitlisted patients across geographic zones utilizing realistic medical, blood compatibility, and transport viability constraints.

## Overview

Allocating organs isn't just about matching a string (`"Heart"` == `"Heart"`). It requires resolving complex constraint networks: Who is the most urgent? Is the blood compatible? Is the hospital 1,000 km away? Does either hospital lack a helipad? If we have to use an ambulance, will the organ expire before it arrives?

This system leverages a heavily augmented Priority Queue algorithm paired with Haversine distance computations to simulate real medical triage efficiently.

### Key Features
* **Priority Queue Resolution**: Patients are strictly ordered by an algorithm calculating `Urgency Score (1-10)` primary and `Days Waiting` tiebreaker secondary.
* **Geographic Transport Intelligence**: Utilizes precise Latitude/Longitude coordinates to compute actual distances between origins and treating hospitals.
* **Smart Transport Mode Allocation**: Identifies whether to dispatch Helicopters (only if both origin/destination hospitals possess marked Heliports and distance >100km) or Ambulances (local or lack of heliport infrastructure).
* **Strict Transport Time vs Viability Test**: Calculates simulated flight/drive hours against hard-coded Organ expiration lifespans (e.g. Heart = 6 hours, Kidney = 48 hours). If transit exceeds viability, the patient is gracefully skipped to prevent organ wastage!
* **Universal Blood Rules**: Complies strictly with real biology (`O-` universal donor, `AB+` universal recipient, Rh factor validations).
* **Dual Interactivity**: Run entirely via a terminal CLI for DevOps, or utilize a Javalin-backed Enterprise Web App Dashboard.

---

## Technology Stack
- **Language**: Java 17
- **Database**: SQLite
- **Web API**: Javalin
- **Dependencies Structure**: Maven (`pom.xml` handles all library dependencies, compilers, and test suites uniformly).
- **Testing**: JUnit 5

---

## Configuration & Usage

### 1. Ensure Dependencies
Ensure you have `java`, `javac`, and `mvn` installed on your machine.
Run `mvn clean install` to pull down standard dependencies like Javalin, SQLite JDBC drivers, and JUnit modules defined inside `pom.xml`.

### 2. Run the Application
The application handles Schema generation automatically and spawns its own lightweight SQLite file-based database (`transplant_system.db`) within the project root.

To execute the server:
```bash
mvn compile exec:java -Dexec.mainClass="com.transplant.cli.Main"
```

You will be prompted to select a Run Mode:
* **Option 1**: Interactive Terminal (CLI)
* **Option 2**: Web App Server (Navigate to `http://localhost:8080`)

### 3. Initialize Mock Data
Regardless of whether you use the CLI or Dashboard, it is highly recommended to populate the system with pre-defined Mock Data.
- In CLI, execute `Option 8. Initialize Mock Data`.
- This rapidly populates various hospitals featuring mock coordinates and boolean Heliport capacities, along with an array of Waitlist candidates possessing various Blood Types and Urgency scores.

---

## Implementation Logistics Deep-Dive

### Why is there a `pom.xml`?
The `pom.xml` (Project Object Model) is the command center for Maven. It tells the Java compiler:
1. Which dependencies to download from the internet to make the project work. Instead of manually installing `.jar` files for Javalin or SQLite drivers, Maven fetches them dynamically based on this file.
2. What version of Java to compile against (we explicitly demand Java 17 natively).
3. How to execute our testing suites when `mvn clean test` is called.

### How Does the SQLite Database Work?
SQLite acts almost identically to standard heavy-weight SQL servers (like PostgreSQL or MySQL)--it uses standard SQL queries, schemas, PRIMARY KEYS, etc. The major separation is that SQLite databases aren't standalone software servers constantly spinning in the background. The entire database is packaged simply inside a single file (`transplant_system.db`) stored right adjacent to the executable, accessed by SQLite driver protocols automatically.

### Why `src/main/java/com/transplant`?
Java enforces rigid namespace scoping. Reverse-domain-naming (`com.someOrg.appname`) structures universally eliminate naming collisions if external libraries are brought in (For example, preventing our local `Patient` model from conflicting with a library using its own `Patient` structure).

The source code itself lives isolated inside `src/main/java` while website frontends and assets are held distinctly within `src/main/resources/public/` so the Web Server (Javalin) can statically mount those files separately away from the application’s backend memory space.

---

## Testing & Verifying
Check out `TESTING_GUIDE.md` for a comprehensive roadmap outlining how to thoroughly manipulate scenario endpoints to watch the Priority Queue dynamically route organs and triage failure boundaries.

Run automated testing using:
```bash
mvn clean test
```


Tasks roadmap

10 Actions/Queries:

1. Register a hospital in the system
2. Register a patient and add them to the waiting list
3. Register an organ donor
4. Harvest an organ from a donor
5. Find the best match between an available organ and a patient on the waiting list
6. Dispatch a transport team to deliver the organ
7. Complete a transplant and remove the patient from the system
8. Calculate the remaining viability of a harvested organ
9. Query the patient list by geographic region
10. Update a patient's urgency score and reorder the waiting list

10 Object Types:

1. Person — abstract base class for people in the system
2. Patient — patient on the waiting list for a transplant
3. Donor — organ donor
4. Hospital — hospital registered in the system with geographic coordinates
5. Organ — abstract base class for available organs
6. Heart — heart-type organ (6-hour viability)
7. Liver — liver-type organ (12-hour viability)
8. Kidney — kidney-type organ (36-hour viability)
9. MatchRecord — record of a match between an organ and a patient
10. TransportTeam — transport team (helicopter or ambulance) assigned to deliver the organ


Collections - TransplantAllocationSystem


Inheritance

Person
    - Patient
    - Donor

Organ
    - Heart
    - Liver
    - Kidney


Service class - TransplantAllocationSystem


Main - cli/Main


Database - file DB in transplant_system.db (sqlite)
DatabaseConnectionManager - singleton (one single instance for the whole project)
    - connection url
    - schema initialization
    - reset
Select, insert, update, delete operations - DAO


Audit - AuditLogger.java
