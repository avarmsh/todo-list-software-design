package todo.service;

import todo.model.*;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

public class TodoService {
    private final Map<Integer, User> users = new LinkedHashMap<>();
    private final Map<Integer, TodoList> lists = new LinkedHashMap<>();
    private final Map<Integer, Task> tasks = new LinkedHashMap<>();
    private final Clock clock;
    private int nextUserId = 1;
    private int nextListId = 1;
    private int nextTaskId = 1;
    private User currentUser;

    public TodoService(Clock clock) {
        this.clock = clock;
    }

    public void register(String username, String password) {
        String name = username.strip();
        if (name.isEmpty() || password.isEmpty()) {
            throw new ServiceException("نام کاربری و رمز عبور الزامی‌اند.");
        }
        if (findUser(name) != null) {
            throw new ServiceException("این نام کاربری قبلاً ثبت شده است.");
        }
        if (password.codePointCount(0, password.length()) < 8) {
            throw new ServiceException("رمز عبور باید دست‌کم ۸ نویسه باشد.");
        }
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        PasswordHash hash = new PasswordHash(
                Base64.getEncoder().encodeToString(salt), hash(password, salt));
        users.put(nextUserId, new User(nextUserId, name, hash));
        nextUserId++;
    }

    public void login(String username, String password) {
        User user = findUser(username.strip());
        if (user == null || password.isEmpty() || !matches(password, user.password())) {
            throw new ServiceException("نام کاربری یا رمز عبور نادرست است.");
        }
        currentUser = user;
    }

    public void logout() {
        currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public void createList(String name) {
        int userId = requireUserId();
        String trimmed = name.strip();
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < 1 || length > 40) {
            throw new ServiceException("نام فهرست باید بین ۱ تا ۴۰ نویسه باشد.");
        }
        for (TodoList list : lists.values()) {
            if (list.ownerId() == userId && list.name().equals(trimmed)) {
                throw new ServiceException("فهرستی با این نام دارید.");
            }
        }
        lists.put(nextListId, new TodoList(nextListId, userId, trimmed));
        nextListId++;
    }

    public List<ListSummary> getLists() {
        int userId = requireUserId();
        List<ListSummary> result = new ArrayList<>();
        for (TodoList list : lists.values()) {
            if (list.ownerId() != userId) {
                continue;
            }
            int pending = 0;
            for (Task task : tasksOf(list.id())) {
                if (task.getStatus() == TaskStatus.PENDING) {
                    pending++;
                }
            }
            result.add(new ListSummary(list.id(), list.name(), pending));
        }
        return result;
    }

    public void deleteList(int listId) {
        findOwnList(listId);
        if (!tasksOf(listId).isEmpty()) {
            throw new ServiceException("فهرست خالی نیست و قابل حذف نیست.");
        }
        lists.remove(listId);
    }

    public void addTask(int listId, String title, String priority, String deadline) {
        findOwnList(listId);
        String newTitle = parseTitle(title);
        Priority newPriority = parsePriority(priority);
        LocalDate newDeadline = deadline.isBlank() ? null : parseDeadline(deadline);
        tasks.put(nextTaskId, new Task(nextTaskId, listId, newTitle, newPriority, newDeadline));
        nextTaskId++;
    }

    public List<Task> getTasks(int listId) {
        findOwnList(listId);
        return tasksOf(listId);
    }

    /** Empty input keeps the old value; "-" removes the deadline. */
    public void editTask(int taskId, String title, String priority, String deadline) {
        Task task = findOwnTask(taskId);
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
    }

    public void changeStatus(int taskId, TaskStatus status) {
        Task task = findOwnTask(taskId);
        if (task.getStatus() == status) {
            throw new ServiceException("کار هم‌اکنون در همین وضعیت است.");
        }
        task.setStatus(status);
    }

    /** Throws if the task does not exist for the current user. */
    public Task getTask(int taskId) {
        return findOwnTask(taskId);
    }

    public void deleteTask(int taskId) {
        findOwnTask(taskId);
        tasks.remove(taskId);
    }

    public List<OverdueTask> getOverdueTasks() {
        int userId = requireUserId();
        LocalDate today = LocalDate.now(clock);
        List<OverdueTask> result = new ArrayList<>();
        for (Task task : tasks.values()) {
            TodoList list = lists.get(task.getListId());
            if (list.ownerId() == userId && task.getStatus() == TaskStatus.PENDING
                    && task.getDeadline() != null && task.getDeadline().isBefore(today)) {
                result.add(new OverdueTask(task, list.name()));
            }
        }
        result.sort(Comparator.comparing((OverdueTask o) -> o.task().getDeadline())
                .thenComparingInt(o -> o.task().getId()));
        return result;
    }

    private int requireUserId() {
        if (currentUser == null) {
            throw new ServiceException("ابتدا وارد حساب شوید.");
        }
        return currentUser.id();
    }

    private User findUser(String username) {
        for (User user : users.values()) {
            if (user.username().equals(username)) {
                return user;
            }
        }
        return null;
    }

    private TodoList findOwnList(int listId) {
        int userId = requireUserId();
        TodoList list = lists.get(listId);
        if (list == null || list.ownerId() != userId) {
            throw new ServiceException("مورد یافت نشد");
        }
        return list;
    }

    private Task findOwnTask(int taskId) {
        requireUserId();
        Task task = tasks.get(taskId);
        if (task == null) {
            throw new ServiceException("مورد یافت نشد");
        }
        findOwnList(task.getListId());
        return task;
    }

    private List<Task> tasksOf(int listId) {
        List<Task> result = new ArrayList<>();
        for (Task task : tasks.values()) {
            if (task.getListId() == listId) {
                result.add(task);
            }
        }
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

    private String hash(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, 256);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean matches(String password, PasswordHash stored) {
        String actual = hash(password, Base64.getDecoder().decode(stored.salt()));
        return MessageDigest.isEqual(actual.getBytes(), stored.hash().getBytes());
    }
}
