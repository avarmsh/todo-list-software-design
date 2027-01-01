package todo.service;

import todo.model.User;
import todo.repository.UserRepository;

/** Stories 1-3. */
public class AuthService {
    private final UserRepository users;
    private final PasswordHasher hasher;
    private final Session session;

    public AuthService(UserRepository users, PasswordHasher hasher, Session session) {
        this.users = users;
        this.hasher = hasher;
        this.session = session;
    }

    public void register(String username, String password) {
        String name = username.strip();
        if (name.isEmpty() || password.isEmpty()) {
            throw new ServiceException("نام کاربری و رمز عبور الزامی‌اند.");
        }
        if (users.findByUsername(name).isPresent()) {
            throw new ServiceException("این نام کاربری قبلاً ثبت شده است.");
        }
        if (password.codePointCount(0, password.length()) < 8) {
            throw new ServiceException("رمز عبور باید دست‌کم ۸ نویسه باشد.");
        }
        users.save(new User(users.nextId(), name, hasher.hash(password)));
    }

    public void login(String username, String password) {
        User user = users.findByUsername(username.strip()).orElse(null);
        if (user == null || password.isEmpty() || !hasher.matches(password, user.password())) {
            throw new ServiceException("نام کاربری یا رمز عبور نادرست است.");
        }
        session.start(user.id());
    }

    public void logout() {
        session.end();
    }

    public boolean isLoggedIn() {
        return session.isActive();
    }
}
