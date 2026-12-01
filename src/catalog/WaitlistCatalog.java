package catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.AvailabilitySlot;
import model.MedicalProfessional;
import model.WaitlistEntry;
import persistence.WaitlistMapper;

public class WaitlistCatalog {

    private final Map<Integer, WaitlistEntry> entries = new LinkedHashMap<>();
    private final WaitlistMapper mapper; // null = kept in memory only (nothing is saved)

    public WaitlistCatalog() {
        this(null);
    }

    // Loads everything already saved in the database.
    public WaitlistCatalog(WaitlistMapper mapper) {
        this.mapper = mapper;
        if (mapper != null) {
            for (WaitlistEntry x : mapper.findAll()) {
                entries.put(x.getEntryId(), x);
            }
        }
    }

    public int add(WaitlistEntry entry) {
        if (mapper != null) {
            mapper.insert(entry);
        }
        entries.put(entry.getEntryId(), entry);
        return entry.getEntryId();
    }

    // Saves the entry and its offers (call after every change).
    public void save(WaitlistEntry entry) {
        if (mapper != null) {
            mapper.update(entry);
        }
    }

    // Returns null if there is no entry with that id.
    public WaitlistEntry getEntry(int entryId) {
        return entries.get(entryId);
    }

    // Waiting entries that fit the freed slot of this professional.
    // Sorted by priority (1 = highest), then by who asked first.
    public List<WaitlistEntry> findEligible(AvailabilitySlot slot, MedicalProfessional professional) {
        List<WaitlistEntry> result = new ArrayList<>();

        if (slot.getProfessional() != professional) {
            throw new IllegalArgumentException("The slot does not belong to this professional.");
        }

        for (WaitlistEntry e : entries.values()) {
            if (e.matches(slot)) {
                result.add(e);
            }
        }

        result.sort(Comparator.comparingInt(WaitlistEntry::getPriority)
                .thenComparing(WaitlistEntry::getRequestDate)
                .thenComparingInt(WaitlistEntry::getEntryId));
        return result;
    }

    // The entry stays in the catalog with status REMOVED, so its history is kept.
    public void remove(int entryId) {
        WaitlistEntry e = entries.get(entryId);
        if (e == null) {
            throw new IllegalArgumentException("No waitlist entry with id " + entryId + ".");
        }
        e.remove();
        save(e);
    }

    public List<WaitlistEntry> getAll() {
        return new ArrayList<>(entries.values());
    }
}
