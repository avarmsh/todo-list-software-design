package todo;

import todo.cli.Cli;
import todo.cli.ConsoleIO;
import todo.repository.TaskRepository;
import todo.repository.TodoListRepository;
import todo.repository.UserRepository;
import todo.repository.memory.InMemoryTaskRepository;
import todo.repository.memory.InMemoryTodoListRepository;
import todo.repository.memory.InMemoryUserRepository;
import todo.service.*;

import java.time.Clock;

/** Composition root: the only place that knows the concrete classes. */
public class Main {
    public static void main(String[] args) {
        UserRepository users = new InMemoryUserRepository();
        TodoListRepository lists = new InMemoryTodoListRepository();
        TaskRepository tasks = new InMemoryTaskRepository();
        Session session = new Session();

        AuthService auth = new AuthService(users, new Pbkdf2PasswordHasher(), session);
        TodoListService listService = new TodoListService(lists, tasks, session);
        TaskService taskService = new TaskService(lists, tasks, session, Clock.systemDefaultZone());

        new Cli(auth, listService, taskService, ConsoleIO.system()).run();
    }
}
