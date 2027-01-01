package todo.repository;

import todo.model.TodoList;

import java.util.List;
import java.util.Optional;

/** Stored items are immutable records. A failed write leaves the stored data unchanged. */
public interface TodoListRepository {
    /**
     * Returns a new id that has never been returned before.
     * @throws DataAccessException if the store cannot be accessed
     */
    int nextId();

    /**
     * Inserts the list, or replaces the list with the same id.
     * @throws DataAccessException if the store cannot be written
     */
    void save(TodoList list);

    /**
     * @return the list with this id, or an empty Optional if there is none
     * @throws DataAccessException if the store cannot be read
     */
    Optional<TodoList> findById(int id);

    /**
     * @return the owner's lists ordered by id; an empty list if the owner has none
     * @throws DataAccessException if the store cannot be read
     */
    List<TodoList> findByOwner(int ownerId);

    /**
     * Removes the list. Does nothing if the id does not exist.
     * @throws DataAccessException if the store cannot be written
     */
    void delete(int id);
}
