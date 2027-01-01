import todo.cli.Cli;
import todo.cli.ConsoleIO;
import todo.repository.TaskRepository;
import todo.repository.TodoListRepository;
import todo.repository.UserRepository;
import todo.repository.memory.InMemoryTaskRepository;
import todo.repository.memory.InMemoryTodoListRepository;
import todo.repository.memory.InMemoryUserRepository;
import todo.service.*;

import java.io.FileInputStream;

public class BehaviorCheck {
    public static void main(String[] args) throws Exception {
        MutableClock clock = new MutableClock();
        UserRepository users = new InMemoryUserRepository();
        TodoListRepository lists = new InMemoryTodoListRepository();
        TaskRepository tasks = new InMemoryTaskRepository();
        Session session = new Session();

        AuthService auth = new AuthService(users, new Pbkdf2PasswordHasher(), session);
        TodoListService listService = new TodoListService(lists, tasks, session);
        TaskService taskService = new TaskService(lists, tasks, session, clock);

        new Cli(auth, listService, taskService, ConsoleIO.of(new FileInputStream("tests/part1.txt"), System.out)).run();
        clock.setDate("2027-01-10");
        new Cli(auth, listService, taskService, ConsoleIO.of(new FileInputStream("tests/part2.txt"), System.out)).run();
    }
}
