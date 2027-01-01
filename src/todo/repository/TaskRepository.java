package todo.repository;

import todo.model.Task;

import java.util.List;
import java.util.Optional;

/**
 * Storage contract: the repository keeps its own snapshot of every task.
 * Returned tasks are copies, so changing one has no effect until save succeeds.
 * A write that throws DataAccessException leaves the stored data unchanged.
 */
public interface TaskRepository {
    /**
     * Returns a new id that has never been returned before.
     * @throws DataAccessException if the store cannot be accessed
     */
    int nextId();

    /**
     * Stores a copy of the task, replacing any task with the same id.
     * @throws DataAccessException if the store cannot be written
     */
    void save(Task task);

    /**
     * @return the task with this id, or an empty Optional if there is none
     * @throws DataAccessException if the store cannot be read
     */
    Optional<Task> findById(int id);

    /**
     * @return the tasks of the list ordered by id; an empty list if it has none
     * @throws DataAccessException if the store cannot be read
     */
    List<Task> findByList(int listId);

    /**
     * Removes the task. Does nothing if the id does not exist.
     * @throws DataAccessException if the store cannot be written
     */
    void delete(int id);
}
