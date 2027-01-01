package todo.cli;

import java.io.Console;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/** Text input and output. Uses the system console when one is available. */
public class ConsoleIO {
    private final Console console;
    private final Scanner scanner;
    private final PrintWriter out;

    private ConsoleIO(Console console, Scanner scanner, PrintWriter out) {
        this.console = console;
        this.scanner = scanner;
        this.out = out;
    }

    public static ConsoleIO system() {
        Console console = System.console();
        if (console != null) {
            return new ConsoleIO(console, null, console.writer());
        }
        return of(System.in, System.out);
    }

    public static ConsoleIO of(InputStream in, PrintStream target) {
        return new ConsoleIO(null, new Scanner(in, StandardCharsets.UTF_8),
                new PrintWriter(target, true, StandardCharsets.UTF_8));
    }

    public void print(String text) {
        out.println(text);
        out.flush();
    }

    /** Returns null when the input has ended. */
    public String read(String prompt) {
        if (console != null) {
            return console.readLine("%s", prompt);
        }
        out.print(prompt);
        out.flush();
        return scanner.hasNextLine() ? scanner.nextLine() : null;
    }
}
