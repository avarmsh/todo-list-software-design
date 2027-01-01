package todo.repository.memory;

import todo.model.User;
import todo.repository.UserRepository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryUserRepository implements UserRepository {
    private final Map<Integer, User> users = new LinkedHashMap<>();
    private int lastId = 0;

    @Override
    public int nextId() { return ++lastId; }

    @Override
    public void save(User user) { users.put(user.id(), user); }

    @Override
    public Optional<User> findByUsername(String username) {
        return users.values().stream()
                .filter(user -> user.username().equals(username))
                .findFirst();
    }
}
