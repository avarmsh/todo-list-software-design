package todo.service;

/** The user who is currently logged in. */
public class Session {
    private Integer userId; // null means guest

    public void start(int userId) { this.userId = userId; }

    public void end() { userId = null; }

    public boolean isActive() { return userId != null; }

    public int requireUserId() {
        if (userId == null) {
            throw new ServiceException("ابتدا وارد حساب شوید.");
        }
        return userId;
    }
}
