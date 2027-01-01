package todo.cli;

import todo.model.Task;
import todo.model.TaskStatus;
import todo.repository.DataAccessException;
import todo.service.*;

import java.util.List;

public class Cli {
    private final AuthService auth;
    private final TodoListService listService;
    private final TaskService taskService;
    private final ConsoleIO io;

    public Cli(AuthService auth, TodoListService listService, TaskService taskService, ConsoleIO io) {
        this.auth = auth;
        this.listService = listService;
        this.taskService = taskService;
        this.io = io;
    }

    public void run() {
        boolean running = true;
        while (running) {
            try {
                running = auth.isLoggedIn() ? userMenu() : guestMenu();
            } catch (ServiceException e) {
                io.print(e.getMessage());
            } catch (DataAccessException e) {
                io.print("خطا در دسترسی به داده‌ها.");
            } catch (EndOfInput e) {
                running = false;
            }
        }
    }

    private boolean guestMenu() {
        io.print("\n1) ثبت‌نام  2) ورود  0) پایان");
        switch (askNumber("انتخاب: ")) {
            case "1" -> {
                auth.register(ask("نام کاربری: "), ask("رمز عبور: "));
                io.print("حساب ساخته شد.");
            }
            case "2" -> {
                auth.login(ask("نام کاربری: "), ask("رمز عبور: "));
                io.print("وارد شدید.");
            }
            case "0" -> {
                return false;
            }
            default -> io.print("گزینه نامعتبر است.");
        }
        return true;
    }

    private boolean userMenu() {
        io.print("\n1) ایجاد فهرست  2) فهرست‌ها  3) حذف فهرست");
        io.print("4) افزودن کار  5) کارهای یک فهرست  6) ویرایش کار");
        io.print("7) تغییر وضعیت  8) حذف کار  9) کارهای عقب‌افتاده");
        io.print("10) خروج از حساب  0) پایان");
        switch (askNumber("انتخاب: ")) {
            case "1" -> {
                listService.createList(ask("نام فهرست: "));
                io.print("فهرست ساخته شد.");
            }
            case "2" -> showLists();
            case "3" -> {
                listService.deleteList(askId("شناسه فهرست: "));
                io.print("فهرست حذف شد.");
            }
            case "4" -> addTask();
            case "5" -> showTasks();
            case "6" -> editTask();
            case "7" -> changeStatus();
            case "8" -> deleteTask();
            case "9" -> showOverdue();
            case "10" -> {
                auth.logout();
                io.print("از حساب خارج شدید.");
            }
            case "0" -> {
                return false;
            }
            default -> io.print("گزینه نامعتبر است.");
        }
        return true;
    }

    private void showLists() {
        List<ListSummary> lists = listService.getLists();
        if (lists.isEmpty()) {
            io.print("هنوز فهرستی ندارید.");
        }
        for (ListSummary list : lists) {
            io.print("[" + list.id() + "] " + list.name() + " | کارهای باقی‌مانده: " + list.pendingCount());
        }
    }

    private void addTask() {
        int listId = askId("شناسه فهرست: ");
        String title = ask("عنوان: ");
        String priority = askNumber("اولویت (1=کم، 2=متوسط، 3=زیاد): ");
        String deadline = askNumber("مهلت yyyy-mm-dd (خالی = بدون مهلت): ");
        taskService.addTask(listId, title, priority, deadline);
        io.print("کار اضافه شد.");
    }

    private void showTasks() {
        List<Task> tasks = taskService.getTasks(askId("شناسه فهرست: "));
        if (tasks.isEmpty()) {
            io.print("این فهرست کاری ندارد.");
        }
        for (Task task : tasks) {
            io.print(format(task));
        }
    }

    private void editTask() {
        int taskId = askId("شناسه کار: ");
        String title = ask("عنوان جدید (خالی = بدون تغییر): ");
        String priority = askNumber("اولویت جدید 1/2/3 (خالی = بدون تغییر): ");
        String deadline = askNumber("مهلت جدید (خالی = بدون تغییر، - = حذف مهلت): ");
        taskService.editTask(taskId, title, priority, deadline);
        io.print("کار ویرایش شد.");
    }

    private void changeStatus() {
        int taskId = askId("شناسه کار: ");
        String choice = askNumber("وضعیت جدید (1=انجام‌شده، 2=انجام‌نشده): ");
        if (!choice.equals("1") && !choice.equals("2")) {
            io.print("گزینه نامعتبر است.");
            return;
        }
        taskService.changeStatus(taskId, choice.equals("1") ? TaskStatus.DONE : TaskStatus.PENDING);
        io.print("وضعیت تغییر کرد.");
    }

    private void deleteTask() {
        int taskId = askId("شناسه کار: ");
        Task task = taskService.getTask(taskId);
        String answer = ask("کار «" + task.getTitle() + "» حذف شود؟ (y/n): ").strip();
        if (answer.equalsIgnoreCase("y") || answer.equals("بله")) {
            taskService.deleteTask(taskId);
            io.print("کار حذف شد.");
        } else {
            io.print("حذف لغو شد.");
        }
    }

    private void showOverdue() {
        List<OverdueTask> overdue = taskService.getOverdueTasks();
        if (overdue.isEmpty()) {
            io.print("کار عقب‌افتاده‌ای ندارید.");
        }
        for (OverdueTask item : overdue) {
            io.print(format(item.task()) + " | فهرست: " + item.listName());
        }
    }

    private String format(Task task) {
        String deadline = task.getDeadline() == null ? "بدون مهلت" : task.getDeadline().toString();
        return "[" + task.getId() + "] " + task.getTitle()
                + " | اولویت: " + task.getPriority().label()
                + " | مهلت: " + deadline
                + " | وضعیت: " + task.getStatus().label();
    }

    private String ask(String prompt) {
        String line = io.read(prompt);
        if (line == null) {
            throw new EndOfInput();
        }
        return line;
    }

    /** Like ask, but converts Persian and Arabic digits to ASCII digits. */
    private String askNumber(String prompt) {
        StringBuilder result = new StringBuilder();
        for (char c : ask(prompt).strip().toCharArray()) {
            result.append(Character.isDigit(c) ? (char) ('0' + Character.digit(c, 10)) : c);
        }
        return result.toString();
    }

    private int askId(String prompt) {
        try {
            return Integer.parseInt(askNumber(prompt));
        } catch (NumberFormatException e) {
            throw new ServiceException("مورد یافت نشد");
        }
    }

    private static class EndOfInput extends RuntimeException {
    }
}
