package todo.repository.memory;

import todo.model.TodoList;
import todo.repository.TodoListRepository;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryTodoListRepository implements TodoListRepository {
    private final Map<Integer, TodoList> items = new LinkedHashMap<>();
    private int lastId = 0;

    @Override
    public int nextId() { return ++lastId; }

    @Override
    public void save(TodoList list) { items.put(list.id(), list); }

    @Override
    public Optional<TodoList> findById(int id) { return Optional.ofNullable(items.get(id)); }

    @Override
    public List<TodoList> findByOwner(int ownerId) {
        return items.values().stream()
                .filter(list -> list.ownerId() == ownerId)
                .sorted(Comparator.comparingInt(TodoList::id))
                .toList();
    }

    @Override
    public void delete(int id) { items.remove(id); }
}
