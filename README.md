# SOEN342-project
## Team

- Oumayma Bennamoun (40264352)
  - Created and updated system sequence diagrams.
  - Designed the export sequence diagram.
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

## Build and run with Maven
From the project root, compile the project and resolve its dependencies:

```bash
mvn compile
```

Start the command-line application:

```bash
mvn exec:java
```

