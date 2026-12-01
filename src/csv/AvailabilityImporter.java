package csv;

import catalog.MedicalProfessionalCatalog;
import catalog.SpecialtyCatalog;

public interface AvailabilityImporter {
    int importFrom(String filePath, MedicalProfessionalCatalog professionalCatalog, SpecialtyCatalog specialtyCatalog);
}