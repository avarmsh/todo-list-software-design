package todo.service;

import todo.model.Task;
import todo.model.TodoList;
import todo.repository.TaskRepository;
import todo.repository.TodoListRepository;

/** The shared rule of stories 4-12: a user reaches only their own lists and tasks. */
public class OwnershipGuard {
    private final TodoListRepository lists;
    private final TaskRepository tasks;
    private final Session session;

    public OwnershipGuard(TodoListRepository lists, TaskRepository tasks, Session session) {
        this.lists = lists;
        this.tasks = tasks;
        this.session = session;
    }

    public TodoList ownList(int listId) {
        int userId = session.requireUserId();
        return lists.findById(listId)
                .filter(list -> list.ownerId() == userId)
                .orElseThrow(() -> new ServiceException("مورد یافت نشد"));
    }

    public Task ownTask(int taskId) {
        session.requireUserId();
        Task task = tasks.findById(taskId)
                .orElseThrow(() -> new ServiceException("مورد یافت نشد"));
        ownList(task.getListId());
        return task;
    }
}
