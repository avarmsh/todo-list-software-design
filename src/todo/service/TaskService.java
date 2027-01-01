package todo.service;

import todo.model.*;
import todo.repository.TaskRepository;
import todo.repository.TodoListRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Stories 7-12. */
public class TaskService {
    private final TodoListRepository lists;
    private final TaskRepository tasks;
    private final Session session;
    private final OwnershipGuard guard;
    private final Clock clock;

    public TaskService(TodoListRepository lists, TaskRepository tasks, Session session, Clock clock) {
        this.lists = lists;
        this.tasks = tasks;
        this.session = session;
        this.guard = new OwnershipGuard(lists, tasks, session);
        this.clock = clock;
    }

    public void addTask(int listId, String title, String priority, String deadline) {
        guard.ownList(listId);
        String newTitle = parseTitle(title);
        Priority newPriority = parsePriority(priority);
        LocalDate newDeadline = deadline.isBlank() ? null : parseDeadline(deadline);
        tasks.save(new Task(tasks.nextId(), listId, newTitle, newPriority, newDeadline));
    }

    public List<Task> getTasks(int listId) {
        guard.ownList(listId);
        return tasks.findByList(listId);
    }

    /** Throws if the task does not exist for the current user. */
    public Task getTask(int taskId) {
        return guard.ownTask(taskId);
    }

    /** Empty input keeps the old value; "-" removes the deadline. */
    public void editTask(int taskId, String title, String priority, String deadline) {
        Task task = guard.ownTask(taskId);
        if (task.getStatus() == TaskStatus.DONE) {
            throw new ServiceException("فقط کار انجام‌نشده قابل ویرایش است.");
        }
        String newTitle = title.isEmpty() ? task.getTitle() : parseTitle(title);
        Priority newPriority = priority.isBlank() ? task.getPriority() : parsePriority(priority);
        LocalDate newDeadline = task.getDeadline();
        if (deadline.strip().equals("-")) {
            newDeadline = null;
        } else if (!deadline.isBlank()) {
            newDeadline = parseDeadline(deadline);
        }
        task.update(newTitle, newPriority, newDeadline);
        tasks.save(task);
    }

    public void changeStatus(int taskId, TaskStatus status) {
        Task task = guard.ownTask(taskId);
        if (task.getStatus() == status) {
            throw new ServiceException("کار هم‌اکنون در همین وضعیت است.");
        }
        task.setStatus(status);
        tasks.save(task);
    }

    public void deleteTask(int taskId) {
        guard.ownTask(taskId);
        tasks.delete(taskId);
    }

    public List<OverdueTask> getOverdueTasks() {
        int userId = session.requireUserId();
        LocalDate today = LocalDate.now(clock);
        List<OverdueTask> result = new ArrayList<>();
        for (TodoList list : lists.findByOwner(userId)) {
            for (Task task : tasks.findByList(list.id())) {
                if (task.getStatus() == TaskStatus.PENDING
                        && task.getDeadline() != null && task.getDeadline().isBefore(today)) {
                    result.add(new OverdueTask(task, list.name()));
                }
            }
        }
        result.sort(Comparator.comparing((OverdueTask o) -> o.task().getDeadline())
                .thenComparingInt(o -> o.task().getId()));
        return result;
    }

    private String parseTitle(String title) {
        String trimmed = title.strip();
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < 1 || length > 80) {
            throw new ServiceException("عنوان کار باید بین ۱ تا ۸۰ نویسه باشد.");
        }
        return trimmed;
    }

    private Priority parsePriority(String input) {
        return switch (input.strip()) {
            case "1" -> Priority.LOW;
            case "2" -> Priority.MEDIUM;
            case "3" -> Priority.HIGH;
            default -> throw new ServiceException("اولویت نامعتبر است.");
        };
    }

    private LocalDate parseDeadline(String input) {
        LocalDate date;
        try {
            date = LocalDate.parse(input.strip());
        } catch (DateTimeParseException e) {
            throw new ServiceException("تاریخ نامعتبر است (قالب: 2027-01-31).");
        }
        if (date.isBefore(LocalDate.now(clock))) {
            throw new ServiceException("مهلت نمی‌تواند قبل از امروز باشد.");
        }
        return date;
    }
}
