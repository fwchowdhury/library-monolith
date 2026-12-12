package library;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** Repository implementation backed by a map. A database version would implement the same interface. */
public final class InMemoryRepository<T, ID> implements Repository<T, ID> {
    private final Map<ID, T> store = new LinkedHashMap<>();
    private final Function<T, ID> idOf;

    public InMemoryRepository(Function<T, ID> idOf) { this.idOf = idOf; }

    @Override public synchronized void save(T item) { store.put(idOf.apply(item), item); }
    @Override public synchronized Optional<T> findById(ID id) { return Optional.ofNullable(store.get(id)); }
    @Override public synchronized List<T> findAll() { return List.copyOf(store.values()); }
}
