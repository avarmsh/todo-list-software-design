import todo.cli.Cli;
import todo.cli.ConsoleIO;
import todo.model.*;
import todo.repository.DataAccessException;
import todo.repository.memory.*;
import todo.service.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** Small checks without any test library. Exit code 1 means at least one check failed. */
public class ServiceChecks {
    private static int passed = 0;
    private static int failed = 0;

    /** Task store that can be told to fail. */
    static class FailingTasks extends InMemoryTaskRepository {
        boolean failWrites = false;
        boolean failReads = false;

        private void checkRead() {
            if (failReads) throw new DataAccessException("read failed", null);
        }

        private void checkWrite() {
            if (failWrites) throw new DataAccessException("write failed", null);
        }

        @Override public void save(Task task) { checkWrite(); super.save(task); }
        @Override public void delete(int id) { checkWrite(); super.delete(id); }
        @Override public java.util.Optional<Task> findById(int id) { checkRead(); return super.findById(id); }
        @Override public List<Task> findByList(int listId) { checkRead(); return super.findByList(listId); }
    }

    /** A fresh application for every group of checks. */
    static class App {
        final MutableClock clock = new MutableClock(); // today is 2027-01-01
        final InMemoryUserRepository users = new InMemoryUserRepository();
        final InMemoryTodoListRepository lists = new InMemoryTodoListRepository();
        final FailingTasks tasks = new FailingTasks();
        final Session session = new Session();
        final AuthService auth = new AuthService(users, new Pbkdf2PasswordHasher(), session);
        final TodoListService listService = new TodoListService(lists, tasks, session);
        final TaskService taskService = new TaskService(lists, tasks, session, clock);

        void loginAs(String name) {
            auth.register(name, "password1");
            auth.login(name, "password1");
        }
    }

    public static void main(String[] args) {
        loginRequired();
        passwordIsHashed();
        invalidOperationsChangeNothing();
        storageFailureChangesNothing();
        repositoryOrderAndErrors();
        overdueTasks();
        boundaryLengths();
        System.out.println("passed: " + passed + ", failed: " + failed);
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    private static boolean throwsType(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
            return false;
        } catch (RuntimeException e) {
            return type.isInstance(e);
        }
    }

    private static void rejected(String name, Runnable action) {
        check(name, throwsType(ServiceException.class, action));
    }

    /** All task fields as one string, for before/after comparison. */
    private static String snapshot(App app, int taskId) {
        Task t = app.tasks.findById(taskId).orElseThrow();
        return t.getId() + "|" + t.getListId() + "|" + t.getTitle() + "|" + t.getPriority()
                + "|" + t.getDeadline() + "|" + t.getStatus();
    }

    private static void loginRequired() {
        App app = new App();
        app.loginAs("ali");
        app.listService.createList("home");
        app.taskService.addTask(1, "task", "1", "");
        app.auth.logout();
        String before = snapshot(app, 1);

        rejected("story 4 needs login", () -> app.listService.createList("work"));
        rejected("story 5 needs login", () -> app.listService.getLists());
        rejected("story 6 needs login", () -> app.listService.deleteList(1));
        rejected("story 7 needs login", () -> app.taskService.addTask(1, "x", "1", ""));
        rejected("story 8 needs login", () -> app.taskService.getTasks(1));
        rejected("story 9 needs login", () -> app.taskService.editTask(1, "x", "", ""));
        rejected("story 10 needs login", () -> app.taskService.changeStatus(1, TaskStatus.DONE));
        rejected("story 11 (read) needs login", () -> app.taskService.getTask(1));
        rejected("story 11 (delete) needs login", () -> app.taskService.deleteTask(1));
        rejected("story 12 needs login", () -> app.taskService.getOverdueTasks());
        check("data unchanged after logged-out calls", snapshot(app, 1).equals(before)
                && app.lists.findByOwner(1).size() == 1 && app.tasks.findByList(1).size() == 1);
    }

    private static void passwordIsHashed() {
        App app = new App();
        app.auth.register("ali", "password1");
        app.auth.register("sara", "password1");
        PasswordHash a = app.users.findByUsername("ali").orElseThrow().password();
        PasswordHash b = app.users.findByUsername("sara").orElseThrow().password();
        check("raw password is not stored", !a.hash().contains("password1") && !a.salt().contains("password1"));
        check("same password gives different salted hashes", !a.salt().equals(b.salt()) && !a.hash().equals(b.hash()));
    }

    private static void invalidOperationsChangeNothing() {
        App app = new App();
        app.loginAs("ali");
        app.listService.createList("home");
        app.taskService.addTask(1, "task", "1", "2027-01-05");
        String before = snapshot(app, 1);

        rejected("edit with one invalid value is rejected",
                () -> app.taskService.editTask(1, "new title", "3", "2020-01-01"));
        rejected("same status is rejected", () -> app.taskService.changeStatus(1, TaskStatus.PENDING));
        rejected("non-empty list is not deleted", () -> app.listService.deleteList(1));
        rejected("invalid priority is rejected", () -> app.taskService.addTask(1, "x", "9", ""));
        rejected("invalid date is rejected", () -> app.taskService.addTask(1, "x", "1", "2027-02-30"));
        app.auth.logout();
        app.loginAs("sara");
        rejected("other user cannot edit the task", () -> app.taskService.editTask(1, "x", "", ""));
        rejected("other user cannot delete the task", () -> app.taskService.deleteTask(1));
        check("data unchanged after rejected operations", snapshot(app, 1).equals(before)
                && app.lists.findById(1).isPresent() && app.tasks.findByList(1).size() == 1);
    }

    private static void storageFailureChangesNothing() {
        App app = new App();
        app.loginAs("ali");
        app.listService.createList("home");
        app.taskService.addTask(1, "task", "1", "2027-01-05");
        String before = snapshot(app, 1);

        app.tasks.failWrites = true;
        check("edit reports save failure", throwsType(DataAccessException.class,
                () -> app.taskService.editTask(1, "new title", "3", "-")));
        check("failed edit keeps old data", snapshot(app, 1).equals(before));
        check("status change reports save failure", throwsType(DataAccessException.class,
                () -> app.taskService.changeStatus(1, TaskStatus.DONE)));
        check("failed status change keeps old data", snapshot(app, 1).equals(before));
        check("add reports save failure", throwsType(DataAccessException.class,
                () -> app.taskService.addTask(1, "x", "1", "")));
        check("delete reports write failure", throwsType(DataAccessException.class,
                () -> app.taskService.deleteTask(1)));
        check("failed add and delete keep old data",
                app.tasks.findByList(1).size() == 1 && snapshot(app, 1).equals(before));

        app.tasks.failWrites = false;
        app.tasks.findById(1).orElseThrow().setStatus(TaskStatus.DONE);
        check("changing a returned task without save has no effect", snapshot(app, 1).equals(before));
    }

    private static void repositoryOrderAndErrors() {
        App app = new App();
        for (int id : new int[] {3, 1, 2}) {
            app.tasks.save(new Task(id, 1, "t" + id, Priority.LOW, null));
            app.lists.save(new TodoList(id, 7, "l" + id));
        }
        check("findByList is sorted by id",
                app.tasks.findByList(1).stream().map(Task::getId).toList().equals(List.of(1, 2, 3)));
        check("findByOwner is sorted by id",
                app.lists.findByOwner(7).stream().map(TodoList::id).toList().equals(List.of(1, 2, 3)));
        check("no result is an empty list or Optional",
                app.tasks.findByList(99).isEmpty() && app.tasks.findById(99).isEmpty()
                        && app.lists.findByOwner(99).isEmpty());

        app.loginAs("ali");
        app.listService.createList("home");
        int listId = app.listService.getLists().get(0).id();
        app.tasks.failReads = true;
        check("read error is not reported as empty", throwsType(DataAccessException.class,
                () -> app.taskService.getTasks(listId)));
        check("read error is not reported as not found", throwsType(DataAccessException.class,
                () -> app.taskService.getTask(1)));

        // The command line shows a separate message for a data access error.
        String input = "5\n" + listId + "\n0\n";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new Cli(app.auth, app.listService, app.taskService,
                ConsoleIO.of(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                        new PrintStream(out))).run();
        check("cli shows the data access message",
                out.toString(StandardCharsets.UTF_8).contains("خطا در دسترسی به داده‌ها."));
    }

    private static void overdueTasks() {
        App app = new App();
        app.loginAs("ali");
        app.listService.createList("home");
        app.listService.createList("work");
        app.taskService.addTask(2, "later", "1", "2027-01-03");   // id 1
        app.taskService.addTask(1, "same a", "1", "2027-01-02");  // id 2
        app.taskService.addTask(2, "same b", "1", "2027-01-02");  // id 3
        app.taskService.addTask(1, "done", "1", "2027-01-02");    // id 4
        app.taskService.addTask(1, "no deadline", "1", "");       // id 5
        app.taskService.addTask(1, "today", "1", "2027-01-10");   // id 6
        app.taskService.changeStatus(4, TaskStatus.DONE);
        app.clock.setDate("2027-01-10");

        List<OverdueTask> overdue = app.taskService.getOverdueTasks();
        check("overdue: by deadline then id, without done, no deadline or today",
                overdue.stream().map(o -> o.task().getId()).toList().equals(List.of(2, 3, 1)));
        check("overdue: list names are correct",
                overdue.stream().map(OverdueTask::listName).toList().equals(List.of("home", "work", "work")));
        check("overdue: deadlines are before today",
                overdue.stream().allMatch(o -> o.task().getDeadline().isBefore(LocalDate.parse("2027-01-10"))));
    }

    private static void boundaryLengths() {
        App app = new App();
        rejected("password with 7 characters is rejected", () -> app.auth.register("ali", "1234567"));
        app.auth.register("  ali  ", "12345678");
        app.auth.login("ali", "12345678");
        check("password with 8 characters and trimmed username work", app.auth.isLoggedIn());

        rejected("list name of only spaces is rejected", () -> app.listService.createList("   "));
        rejected("list name with 41 characters is rejected", () -> app.listService.createList("a".repeat(41)));
        app.listService.createList("a");
        app.listService.createList("  " + "b".repeat(40) + "  ");
        check("list names with 1 and 40 characters are accepted", app.listService.getLists().size() == 2);

        rejected("empty title is rejected", () -> app.taskService.addTask(1, " ", "1", ""));
        rejected("title with 81 characters is rejected",
                () -> app.taskService.addTask(1, "a".repeat(81), "1", ""));
        app.taskService.addTask(1, "a", "1", "");
        app.taskService.addTask(1, " " + "b".repeat(80) + " ", "1", "");
        check("titles with 1 and 80 characters are accepted", app.taskService.getTasks(1).size() == 2);
    }
}
