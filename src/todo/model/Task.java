package todo.model;

import java.time.LocalDate;

public class Task {
    private final int id;
    private final int listId;
    private String title;
    private Priority priority;
    private LocalDate deadline; // null means no deadline
    private TaskStatus status = TaskStatus.PENDING;

    public Task(int id, int listId, String title, Priority priority, LocalDate deadline) {
        this.id = id;
        this.listId = listId;
        this.title = title;
        this.priority = priority;
        this.deadline = deadline;
    }

    /** An independent copy, so that unsaved changes never touch stored data. */
    public Task copy() {
        Task copy = new Task(id, listId, title, priority, deadline);
        copy.status = status;
        return copy;
    }

    public int getId() { return id; }
    public int getListId() { return listId; }
    public String getTitle() { return title; }
    public Priority getPriority() { return priority; }
    public LocalDate getDeadline() { return deadline; }
    public TaskStatus getStatus() { return status; }

    public void update(String title, Priority priority, LocalDate deadline) {
        this.title = title;
        this.priority = priority;
        this.deadline = deadline;
    }

    public void setStatus(TaskStatus status) { this.status = status; }
}
