import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ResourceCatalog {

    private final Map<Integer, Resource> resources = new LinkedHashMap<>();

    public void add(Resource resource) {
        resources.put(resource.getResourceId(), resource);
    }

    public Resource getResource(int resourceId) {
        return resources.get(resourceId);
    }

    public List<Resource> getAll() {
        return new ArrayList<>(resources.values());
    }
}