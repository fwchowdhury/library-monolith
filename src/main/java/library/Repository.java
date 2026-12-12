package library;

import java.util.List;
import java.util.Optional;

/** Repository pattern: the rest of the app talks to this interface, not to a database. */
public interface Repository<T, ID> {
    void save(T item);
    Optional<T> findById(ID id);
    List<T> findAll();
}
