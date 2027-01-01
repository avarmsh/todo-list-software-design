package todo;

import todo.cli.Cli;
import todo.cli.ConsoleIO;
import todo.service.TodoService;

import java.time.Clock;

public class Main {
    public static void main(String[] args) {
        TodoService service = new TodoService(Clock.systemDefaultZone());
        new Cli(service, ConsoleIO.system()).run();
    }
}
