package catalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Resource;
import persistence.ResourceMapper;

public class ResourceCatalog {

    private final Map<Integer, Resource> resources = new LinkedHashMap<>();
    private final ResourceMapper mapper; // null = kept in memory only (nothing is saved)

    public ResourceCatalog() {
        this(null);
    }

    // Loads everything already saved in the database.
    public ResourceCatalog(ResourceMapper mapper) {
        this.mapper = mapper;
        if (mapper != null) {
            for (Resource x : mapper.findAll()) {
                resources.put(x.getResourceId(), x);
            }
        }
    }

    public void add(Resource resource) {
        if (mapper != null) {
            mapper.insert(resource);
        }
        resources.put(resource.getResourceId(), resource);
    }

    public Resource getResource(int resourceId) {
        return resources.get(resourceId);
    }

    public List<Resource> getAll() {
        return new ArrayList<>(resources.values());
    }
}