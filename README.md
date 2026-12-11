# SOEN342-project

- **Final artifacts:** `Iteration3/`
- **Archived artifacts:** `archives/Iteration1/` and `archives/Iteration2/`

## Demo
[Iteration 4 Final Demonstration Video](https://drive.google.com/file/d/1pnPIbxn8oiyvW3bbgvgY9b6ktR8fpDSx/view)
https://drive.google.com/file/d/1pnPIbxn8oiyvW3bbgvgY9b6ktR8fpDSx/view

## Team

- Oumayma Bennamoun (40264352)
  - Created and updated system sequence diagrams covering different success and failure scenarios for Iteration II and III.
  - Defined system operations and operation contracts for Iteration I.
  - Designed the export sequence diagram.
  - Fixed referral-booking associations in the code.
  - Recorded and prepared the final project demonstration video.
- Zeynep Ozcan (40309273)
  - Created and updated UML domain, class, and data model diagrams.
  - Updated diagrams and appointment designs to reflect new requirements.
  - Implemented CSV availability import and export.
  - Implemented iCalendar export and terminal options.
  - Implemented referrals and resource allocation.
  - Added OCL rules for appointments and sample export data.
- Gayane Petrosyan (40311469, Team Lead)
  - Created use-case, interaction, class, and sequence diagrams and updated them for Iteration II.
  - Implemented appointment booking, catalogs, and availability search.
  - Implemented recurring availability and terminal workflows.
  - Added OCL constraints and organized project diagrams and code.
  - Implemented waitlist, consultation, insurance, and clinical record features.
  - Implemented SQLite persistence and database mappers.

## Requirements
- Java 17
- Maven

## Build, run, and test
From the project root, compile and resolve dependencies:

```bash
mvn compile
```

Run the command-line application:

```bash
mvn exec:java
```

Run the OCL tests:

```bash
mvn test
```
