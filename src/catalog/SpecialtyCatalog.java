package catalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Specialty;
import persistence.SpecialtyMapper;

public class SpecialtyCatalog {

    private final Map<Integer, Specialty> specialties = new LinkedHashMap<>();
    private final SpecialtyMapper mapper; // null = kept in memory only (nothing is saved)

    public SpecialtyCatalog() {
        this(null);
    }

    // Loads everything already saved in the database.
    public SpecialtyCatalog(SpecialtyMapper mapper) {
        this.mapper = mapper;
        if (mapper != null) {
            for (Specialty x : mapper.findAll()) {
                specialties.put(x.getSpecialtyId(), x);
            }
        }
    }

    public void add(Specialty specialty) {
        if (mapper != null) {
            mapper.insert(specialty);
        }
        specialties.put(specialty.getSpecialtyId(), specialty);
    }

    public Specialty getSpecialty(int specialtyId) {
        return specialties.get(specialtyId);
    }


    public Specialty findByName(String name) {
        if (name == null) {
            return null;
        }
        String wanted = name.trim();
        for (Specialty s : specialties.values()) {
            if (s.getName().equalsIgnoreCase(wanted)) {
                return s;
            }
        }
        return null;
    }

    public List<Specialty> getAll() {
        return new ArrayList<>(specialties.values());
    }
}