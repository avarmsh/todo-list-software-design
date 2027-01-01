package todo.repository;

import todo.model.User;

import java.util.Optional;

/** Stored items are immutable records. A failed write leaves the stored data unchanged. */
public interface UserRepository {
    /**
     * Returns a new id that has never been returned before.
     * @throws DataAccessException if the store cannot be accessed
     */
    int nextId();

    /**
     * Inserts the user, or replaces the user with the same id.
     * @throws DataAccessException if the store cannot be written
     */
    void save(User user);

    /**
     * Finds a user by exact username.
     * @return the user, or an empty Optional if there is no such user
     * @throws DataAccessException if the store cannot be read (never reported as empty)
     */
    Optional<User> findByUsername(String username);
}
