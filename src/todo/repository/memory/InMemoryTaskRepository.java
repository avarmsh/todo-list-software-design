package todo.repository.memory;

import todo.model.Task;
import todo.repository.TaskRepository;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryTaskRepository implements TaskRepository {
    private final Map<Integer, Task> items = new LinkedHashMap<>();
    private int lastId = 0;

    @Override
    public int nextId() { return ++lastId; }

    @Override
    public void save(Task task) { items.put(task.getId(), task.copy()); }

    @Override
    public Optional<Task> findById(int id) { return Optional.ofNullable(items.get(id)).map(Task::copy); }

    @Override
    public List<Task> findByList(int listId) {
        return items.values().stream()
                .filter(task -> task.getListId() == listId)
                .sorted(Comparator.comparingInt(Task::getId))
                .map(Task::copy)
                .toList();
    }

    @Override
    public void delete(int id) { items.remove(id); }
}
