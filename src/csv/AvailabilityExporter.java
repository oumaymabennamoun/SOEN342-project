package csv;

import catalog.MedicalProfessionalCatalog;

public interface AvailabilityExporter {
    int exportTo(String filePath, MedicalProfessionalCatalog professionalCatalog);
}
