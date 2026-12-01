package catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.AvailabilitySlot;
import model.MedicalProfessional;
import model.WaitlistEntry;

public class WaitlistCatalog {

    private final Map<Integer, WaitlistEntry> entries = new LinkedHashMap<>();

    public int add(WaitlistEntry entry) {
        entries.put(entry.getEntryId(), entry);
        return entry.getEntryId();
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
    }

    public List<WaitlistEntry> getAll() {
        return new ArrayList<>(entries.values());
    }
}
