package todo.service;

import todo.model.Task;

public record OverdueTask(Task task, String listName) {
}
