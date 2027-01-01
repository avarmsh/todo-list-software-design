import todo.cli.Cli;
import todo.cli.ConsoleIO;
import todo.service.TodoService;
import java.io.FileInputStream;

public class BehaviorCheck {
    public static void main(String[] args) throws Exception {
        MutableClock clock = new MutableClock();
        TodoService service = new TodoService(clock);
        new Cli(service, ConsoleIO.of(new FileInputStream("tests/part1.txt"), System.out)).run();
        clock.setDate("2027-01-10");
        new Cli(service, ConsoleIO.of(new FileInputStream("tests/part2.txt"), System.out)).run();
    }
}
