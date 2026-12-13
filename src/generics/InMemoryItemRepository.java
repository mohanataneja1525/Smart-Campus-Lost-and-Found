package generics;

import models.CampusItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Type-safe generic in-memory repository for CampusItem subclasses using the diamond operator.
 */
public class InMemoryItemRepository<T extends CampusItem> implements Repository<T> {

    private final Map<Integer, T> storage = new LinkedHashMap<>();

    @Override
    public void save(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null.");
        }
        storage.put(item.getItemId(), item);
    }

    @Override
    public T findById(int id) {
        return storage.get(id);
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public boolean deleteById(int id) {
        return storage.remove(id) != null;
    }

    public int count() {
        return storage.size();
    }

    public void clear() {
        storage.clear();
    }
}
