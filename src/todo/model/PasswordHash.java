package todo.model;

/** Value object: salted hash of a password (Base64 strings). */
public record PasswordHash(String salt, String hash) {
}
