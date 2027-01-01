package todo.service;

import todo.model.TaskStatus;
import todo.model.TodoList;
import todo.repository.TaskRepository;
import todo.repository.TodoListRepository;

import java.util.ArrayList;
import java.util.List;

/** Stories 4-6. */
public class TodoListService {
    private final TodoListRepository lists;
    private final TaskRepository tasks;
    private final OwnershipGuard guard;
    private final Session session;

    public TodoListService(TodoListRepository lists, TaskRepository tasks, Session session) {
        this.lists = lists;
        this.tasks = tasks;
        this.session = session;
        this.guard = new OwnershipGuard(lists, tasks, session);
    }

    public void createList(String name) {
        int userId = session.requireUserId();
        String trimmed = name.strip();
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < 1 || length > 40) {
            throw new ServiceException("نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        }
        for (TodoList list : lists.findByOwner(userId)) {
            if (list.name().equals(trimmed)) {
                throw new ServiceException("فهرستی با این نام دارید.");
            }
        }
        lists.save(new TodoList(lists.nextId(), userId, trimmed));
    }

    public List<ListSummary> getLists() {
        int userId = session.requireUserId();
        List<ListSummary> result = new ArrayList<>();
        for (TodoList list : lists.findByOwner(userId)) {
            int pending = (int) tasks.findByList(list.id()).stream()
                    .filter(task -> task.getStatus() == TaskStatus.PENDING)
                    .count();
            result.add(new ListSummary(list.id(), list.name(), pending));
        }
        return result;
    }

    public void deleteList(int listId) {
        guard.ownList(listId);
        if (!tasks.findByList(listId).isEmpty()) {
            throw new ServiceException("فهرست خالی نیست و قابل حذف نیست.");
        }
        lists.delete(listId);
    }
}
